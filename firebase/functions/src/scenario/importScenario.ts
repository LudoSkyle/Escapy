import { FieldValue, Timestamp } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireExistingAccount, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db } from "../core/firestore";
import { validateDurationMinutes, validateGameTitle } from "../game/game";
import { validateHintId, validateHintLimit, validateHintMission, validateHintText } from "../game/hint";
import { validateHintTrigger } from "../game/hintTrigger";
import { isQrToken, MISSIONS_PER_GAME_LIMIT, MissionTrigger, validateMission, validateMissionId, withQrTokens } from "../game/mission";
import {
  expiresAtFrom,
  INTRO_SOUNDS,
  SCENARIO_HINTS_LIMIT,
  SCENARIOS,
  scenarioOf,
  ScenarioHint,
  SCENARIOS_PER_USER,
  validateCharacter,
  validateEpilogue,
  validateIntro,
  validateScenarioId,
  validateSound,
} from "./scenario";

/**
 * Creates a scenario of the user who calls from a whole one, as an archive of the app carries it: its
 * settings, its missions and its hints, in their order, checked as each is checked when written one
 * by one, in one transaction. The ids of its missions and hints are kept, and so are the codes of its
 * QR codes, well formed and each once: a printed code still works in the scenario imported again. The
 * images of its hints are reserved, for the app to send them, then confirmed by
 * completeScenarioImport. The app chooses the id: sent again, nothing is created twice.
 */
export const importScenario = onCall(async (request): Promise<{ scenarioId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const scenarioId = validateScenarioId(data.scenarioId);
  const settings = {
    title: validateGameTitle(data.title),
    durationMinutes: validateDurationMinutes(data.durationMinutes),
    intro: validateIntro(data.intro ?? ""),
    hintLimit: data.hintLimit == null ? null : validateHintLimit(data.hintLimit),
    introSound: validateSound(data.introSound ?? null, INTRO_SOUNDS, undefined),
    epilogueWon: validateEpilogue(data.epilogueWon ?? ""),
    epilogueLost: validateEpilogue(data.epilogueLost ?? ""),
    character: validateCharacter(data.character ?? null),
  };
  const missions = importedMissions(data.missions);
  const missionIds = missions.map((mission) => mission.id);
  const hints = importedHints(data.hints, missionIds);
  await requireExistingAccount(uid);

  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = scenarioOf(scenarioId);
    const existing = (await transaction.get(scenario)).data();
    if (existing) {
      if (existing.ownerId === uid) return;
      throw failure("not-found", "SCENARIO_NOT_FOUND", "No scenario of this user has this id");
    }
    const kept = await transaction.get(
      db().collection(SCENARIOS).where("ownerId", "==", uid).where("expiresAt", ">", Timestamp.fromMillis(nowMs)).count(),
    );
    if (kept.data().count >= SCENARIOS_PER_USER) {
      throw failure("resource-exhausted", "TOO_MANY_SCENARIOS", `A user keeps ${SCENARIOS_PER_USER} scenarios at most`);
    }
    transaction.create(scenario, {
      ...settings,
      ownerId: uid,
      missions,
      hints,
      // The images to send, each hint already in its place: completeScenarioImport drops one never sent
      pendingHintImages: hints.filter((hint) => hint.hasImage).map((hint) => hint.id),
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
      expiresAt: expiresAtFrom(nowMs),
    });
  });
  return { scenarioId };
});

/**
 * The missions of an imported scenario, each checked against the others, as one written alone is:
 * a mission follows another of the scenario, never itself even through others, whatever their order.
 */
function importedMissions(raw: unknown): Array<Record<string, unknown> & { id: string }> {
  if (!Array.isArray(raw)) {
    throw failure("invalid-argument", "SCENARIO_INVALID", "The missions are a list");
  }
  if (raw.length > MISSIONS_PER_GAME_LIMIT) {
    throw failure("resource-exhausted", "TOO_MANY_MISSIONS", `A scenario has ${MISSIONS_PER_GAME_LIMIT} missions at most`);
  }
  const entries = raw.map((mission) => {
    if (typeof mission !== "object" || mission === null || Array.isArray(mission)) {
      throw failure("invalid-argument", "SCENARIO_INVALID", "A mission is an object");
    }
    return mission as Record<string, unknown>;
  });
  const ids = entries.map((mission) => validateMissionId(mission.id));
  if (new Set(ids).size !== ids.length) {
    throw failure("invalid-argument", "SCENARIO_INVALID", "Two missions have the same id");
  }
  // Read as sent: the chain of the triggers is walked through the others, which are checked in turn
  const triggers = new Map(entries.map((mission, index) => [ids[index], mission.trigger as MissionTrigger]));
  const usedTokens = new Set<string>();
  const keptToken = (token: unknown): string | undefined => {
    if (!isQrToken(token) || usedTokens.has(token)) return undefined;
    usedTokens.add(token);
    return token;
  };
  return entries.map((mission, index) => {
    const id = ids[index];
    const others = new Map([...triggers].filter(([otherId]) => otherId !== id));
    const definition = validateMission(mission, id, others);
    const previous = { solveQrToken: keptToken(mission.solveQrToken), unlockQrToken: keptToken(mission.unlockQrToken) };
    return { id, ...withQrTokens(definition, previous) };
  });
}

/** The hints of an imported scenario, in their order: a text, or an image with a caption that may be empty. */
function importedHints(raw: unknown, missionIds: string[]): ScenarioHint[] {
  if (raw === undefined || raw === null) return [];
  if (!Array.isArray(raw)) {
    throw failure("invalid-argument", "SCENARIO_INVALID", "The hints are a list");
  }
  if (raw.length > SCENARIO_HINTS_LIMIT) {
    throw failure("resource-exhausted", "TOO_MANY_HINTS", `A scenario prepares ${SCENARIO_HINTS_LIMIT} hints at most`);
  }
  const hints = raw.map((entry): ScenarioHint => {
    if (typeof entry !== "object" || entry === null || Array.isArray(entry)) {
      throw failure("invalid-argument", "SCENARIO_INVALID", "A hint is an object");
    }
    const hint = entry as Record<string, unknown>;
    const hasImage = hint.hasImage === true;
    return {
      id: validateHintId(hint.id),
      text: validateHintText(hint.text ?? "", hasImage),
      hasImage,
      missionId: validateHintMission(hint.missionId, missionIds),
      trigger: validateHintTrigger(hint.trigger ?? null, missionIds),
    };
  });
  if (new Set(hints.map((hint) => hint.id)).size !== hints.length) {
    throw failure("invalid-argument", "SCENARIO_INVALID", "Two hints have the same id");
  }
  return hints;
}
