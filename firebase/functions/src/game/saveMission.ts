import { FieldValue, Timestamp } from "firebase-admin/firestore";
import { Action } from "../core/actions";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { MISSIONS_PER_GAME_LIMIT, MissionState, validateMission, validateMissionId, withQrTokens } from "./mission";
import { Journal, UnlockCause } from "./journal";
import {
  afterClosing,
  closedChange,
  hasNoAttemptLeft,
  isDue,
  masterMissionOf,
  readMissions,
  reopenedChange,
  visibleMissionData,
  visibleMissionOf,
} from "./missionData";
import { onGame, playedMsAt } from "./timer";

/**
 * Creates or changes a mission of a game, for its game master, before the game starts or while it is
 * played. The app chooses the id: sent again, a creation creates nothing twice. While the game is
 * played, a mission whose trigger already happened goes on at once, and the players see a change of
 * an active mission at once; a limit of attempts its wrong answers reach closes it, a limit raised or
 * removed opens it again.
 */
export const saveMission: Action = async (request): Promise<{ missionId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const missionId = validateMissionId(data.missionId);

  const outcome = await onGame(uid, data.gameId, true, async ({ transaction, game, data: current, nowMs }) => {
    // Finished, possibly just now on time: nothing more is read nor written
    if (current.status === "FINISHED") return "FINISHED";
    const missions = await readMissions(transaction, game);
    const existing = missions.find((mission) => mission.id === missionId);
    if (!existing && missions.length >= MISSIONS_PER_GAME_LIMIT) {
      throw failure("resource-exhausted", "TOO_MANY_MISSIONS", `A game has ${MISSIONS_PER_GAME_LIMIT} missions at most`);
    }
    const otherTriggers = new Map(
      missions.filter((mission) => mission.id !== missionId).map((mission) => [mission.id, mission.data.trigger]),
    );
    const definition = withQrTokens(validateMission(data, missionId, otherTriggers), existing?.data);

    const isStarted = current.status !== "WAITING";
    const state: MissionState = existing?.data.state ?? "LOCKED";
    const playedMs = playedMsAt(current, nowMs);
    const unlocksNow = isStarted && state === "LOCKED" && isDue(missions, definition.trigger);
    const unlocked = unlocksNow ? { state: "ACTIVE", unlockedAt: Timestamp.now(), unlockedPlayedMs: playedMs } : {};
    // A new limit of attempts closes an active mission whose wrong answers reach it already, and opens
    // again a closed one it leaves attempts to
    const limited = { ...existing?.data, ...definition };
    const closesNow = state === "ACTIVE" && hasNoAttemptLeft(limited);
    const reopensNow = state === "CLOSED" && !hasNoAttemptLeft(limited);
    const attempts = closesNow ? closedChange(nowMs, playedMs) : reopensNow ? reopenedChange() : {};
    const stored = { ...(existing?.data ?? { state, createdAt: FieldValue.serverTimestamp() }), ...definition, ...unlocked, ...attempts };
    if (existing) {
      transaction.update(masterMissionOf(game, missionId), { ...definition, ...unlocked, ...attempts });
    } else {
      transaction.create(masterMissionOf(game, missionId), stored);
    }
    if (stored.state !== "LOCKED") {
      transaction.set(visibleMissionOf(game, missionId), visibleMissionData(stored));
    }
    const journal = new Journal(transaction, game, nowMs);
    if (unlocksNow) {
      const trigger = definition.trigger;
      const cause: UnlockCause = trigger.type === "AFTER_MISSION"
        ? { cause: "AFTER_MISSION", afterMissionTitle: missions.find((mission) => mission.id === trigger.missionId)?.data.title ?? "" }
        : { cause: "ON_START" };
      journal.add({ type: "MISSION_UNLOCKED", missionId, missionTitle: definition.title, ...cause });
    }
    if (closesNow && existing) {
      afterClosing(transaction, game, missions, { id: missionId, data: stored }, journal, playedMs);
    }
    return "SAVED";
  });

  if (outcome === "FINISHED") {
    throw failure("failed-precondition", "GAME_FINISHED", "The game is over");
  }
  return { missionId };
};
