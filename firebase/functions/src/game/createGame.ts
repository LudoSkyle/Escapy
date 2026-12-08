import { FieldValue, Timestamp } from "firebase-admin/firestore";
import { Action } from "../core/actions";
import { requestData, requireExistingAccount, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { readPremium } from "../core/premium";
import { db, GAMES, JOIN_CODES } from "../core/firestore";
import {
  FREE_ACTIVE_GAMES,
  PREMIUM_ACTIVE_GAMES,
  ACTIVE_STATUSES,
  GameStatus,
  PARTICIPANT_IDS,
  randomJoinCode,
  validateDurationMinutes,
  validateGameTitle,
  validateMaxPlayers,
} from "./game";
import { epilogueOf, readActiveRoles, readMember, setupOf, userGameOf } from "./gameData";
import { MISSION_STATE_LOCKED, masterMissionOf } from "./missionData";
import { hintsOf, missionsOf, readOwnedScenario, scenarioHintImagePath, validateScenarioId } from "../scenario/scenario";
import { bucket } from "../core/storage";
import { HINT_LIMIT, hintImagePath, preparedHintOf, SENT_HINT_COUNT, validateHintLimit } from "./hint";
import { hasTriggers, HINT_TRIGGERS_PENDING } from "./hintTrigger";
import { logger } from "firebase-functions/v2";

/** A clash among 31^6 codes is rare: a few tries are plenty. */
const JOIN_CODE_TRIES = 5;

export interface CreateGameResponse {
  gameId: string;
  joinCode: string;
}

/**
 * Creates a waiting game run by the user who calls, with a code nobody else has, and returns both.
 * The user joins no game: they run it, as long as they play none not finished yet. From a scenario of theirs, the game takes a copy of its
 * missions, their ids and order kept, of its intro, its epilogues and its character: a later change of the scenario, or its end,
 * leaves the game as it is.
 */
export const createGame: Action = async (request): Promise<CreateGameResponse> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const title = validateGameTitle(data.title);
  const durationMinutes = validateDurationMinutes(data.durationMinutes);
  const maxPlayers = validateMaxPlayers(data.maxPlayers);
  // The app offers the limit of the scenario; left out, there is none
  const hintLimit = data.hintLimit === undefined ? null : validateHintLimit(data.hintLimit);
  const scenarioId = data.scenarioId == null ? null : validateScenarioId(data.scenarioId);
  await requireExistingAccount(uid);

  const running = await db()
    .collection(GAMES)
    .where("masterId", "==", uid)
    .where("status", "in", ACTIVE_STATUSES)
    .count()
    .get();
  const limit = (await readPremium(uid, Date.now())) ? PREMIUM_ACTIVE_GAMES : FREE_ACTIVE_GAMES;
  if (running.data().count >= limit) {
    throw failure("resource-exhausted", "TOO_MANY_GAMES", `This user runs at most ${limit} unfinished games at once`);
  }

  const master = await readMember(uid);
  const game = db().collection(GAMES).doc();
  // The prepared hints with an image, copied into the game once it exists: Storage is no part of a
  // transaction, and a file copied first would stay under a game that may never be created
  let imageHintIds: string[] = [];
  for (let attempt = 0; attempt < JOIN_CODE_TRIES; attempt++) {
    const joinCode = randomJoinCode();
    const code = db().collection(JOIN_CODES).doc(joinCode);
    const created = await db().runTransaction(async (transaction) => {
      if ((await transaction.get(code)).exists) {
        return false;
      }
      // A player runs no game while they play one; a game master may run several, within the limit
      if ((await readActiveRoles(uid, transaction)).isPlaying) {
        throw failure("failed-precondition", "ALREADY_PLAYING", "This user plays an unfinished game: they cannot create one");
      }
      // Read in the same transaction: a scenario expired or deleted meanwhile reads as none
      const scenario = scenarioId === null ? null : await readOwnedScenario(transaction, scenarioId, uid, Date.now());
      const status: GameStatus = "WAITING";
      transaction.create(code, { gameId: game.id, createdAt: FieldValue.serverTimestamp() });
      transaction.create(userGameOf(uid, game.id), {
        title,
        isMaster: true,
        master,
        status,
        durationMinutes,
        playerCount: 0,
        createdAt: FieldValue.serverTimestamp(),
      });
      transaction.create(game, {
        title,
        durationMinutes,
        maxPlayers,
        status,
        masterId: uid,
        master,
        memberIds: [uid],
        [PARTICIPANT_IDS]: [uid],
        playerCount: 0,
        joinCode,
        [HINT_LIMIT]: hintLimit,
        [SENT_HINT_COUNT]: 0,
        // The sounds of its scenario, which the phones of the players play, and its character, who
        // speaks in place of the game master
        ...(scenario === null ? {} : { introSound: scenario.introSound ?? null, character: scenario.character ?? null }),
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
        ...(scenario !== null && hasTriggers(hintsOf(scenario)) ? { [HINT_TRIGGERS_PENDING]: true } : {}),
      });
      if (scenario !== null) {
        imageHintIds = copyScenario(transaction, game, scenario);
      }
      return true;
    });
    if (created) {
      if (scenarioId !== null) await copyHintImages(scenarioId, game.id, imageHintIds);
      return { gameId: game.id, joinCode };
    }
  }
  throw new Error("No free join code after several tries");
};

/**
 * The missions of a scenario as the locked missions of a game, and its hints as the hints the game
 * master sends in one gesture or that go on their own, all in their order: each a microsecond after the one before, as they
 * are read by their creation time. Its intro waits for the start, its epilogues for the end. Returns
 * the hints with an image.
 */
function copyScenario(
  transaction: FirebaseFirestore.Transaction,
  game: FirebaseFirestore.DocumentReference,
  scenario: FirebaseFirestore.DocumentData,
): string[] {
  const nowMs = Date.now();
  const seconds = Math.floor(nowMs / 1000);
  const timeAt = (index: number) => new Timestamp(seconds, (nowMs - seconds * 1000) * 1_000_000 + index * 1000);
  missionsOf(scenario).forEach(({ id, ...definition }, index) => {
    transaction.create(masterMissionOf(game, id), { ...definition, state: MISSION_STATE_LOCKED, createdAt: timeAt(index) });
  });
  const hints = hintsOf(scenario);
  hints.forEach((hint, index) => {
    transaction.create(preparedHintOf(game, hint.id), {
      text: hint.text,
      hasImage: hint.hasImage,
      missionId: hint.missionId ?? null,
      trigger: hint.trigger ?? null,
      createdAt: timeAt(index),
      sentAt: null,
    });
  });
  const intro = (scenario.intro as string | undefined) ?? "";
  if (intro.length > 0) {
    transaction.create(setupOf(game), { intro });
  }
  const won = (scenario.epilogueWon as string | undefined) ?? "";
  const lost = (scenario.epilogueLost as string | undefined) ?? "";
  if (won.length > 0 || lost.length > 0) {
    transaction.create(epilogueOf(game), { won, lost });
  }
  return hints.filter((hint) => hint.hasImage).map((hint) => hint.id);
}

/**
 * The images of the prepared hints, copied where the hints of the game keep theirs: readable by the
 * players once sent. A copy that fails leaves its hint without image, which sending then refuses.
 */
async function copyHintImages(scenarioId: string, gameId: string, hintIds: string[]): Promise<void> {
  await Promise.all(
    hintIds.map(async (hintId) => {
      try {
        await bucket().file(scenarioHintImagePath(scenarioId, hintId)).copy(bucket().file(hintImagePath(gameId, hintId)));
      } catch (error) {
        logger.warn("Failed to copy the image of a prepared hint", { gameId, hintId, error });
      }
    }),
  );
}
