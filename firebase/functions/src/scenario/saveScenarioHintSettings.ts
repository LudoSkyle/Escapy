import { FieldValue } from "firebase-admin/firestore";
import { Action } from "../core/actions";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db } from "../core/firestore";
import { validateHintId, validateHintMission } from "../game/hint";
import { validateHintTrigger } from "../game/hintTrigger";
import { nextExpiresAt, hintsOf, missionsOf, readOwnedScenario, scenarioOf, validateScenarioId } from "./scenario";

/**
 * Sets the settings of a hint of a scenario of the user who calls, for the games made from it: the
 * mission it helps with (`missionId`), whose hints are its tiers in their order, or none; and what
 * sends it on its own (`trigger`: minutes of play, minutes before the end, a mission solved), or
 * nothing, the game master sending it by hand. Each mission is one of the scenario. Safe to call
 * again. Keeps the scenario 48 hours more.
 */
export const saveScenarioHintSettings: Action = async (request): Promise<{ hintId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const scenarioId = validateScenarioId(data.scenarioId);
  const hintId = validateHintId(data.hintId);

  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = await readOwnedScenario(transaction, scenarioId, uid, nowMs);
    const expiresAt = await nextExpiresAt(transaction, uid, nowMs, scenario);
    const hints = hintsOf(scenario);
    if (!hints.some((hint) => hint.id === hintId)) {
      throw failure("not-found", "HINT_NOT_FOUND", "No hint of this scenario has this id");
    }
    const missionIds = missionsOf(scenario).map((mission) => mission.id);
    const missionId = validateHintMission(data.missionId, missionIds);
    const trigger = validateHintTrigger(data.trigger, missionIds);
    transaction.update(scenarioOf(scenarioId), {
      hints: hints.map((hint) => (hint.id === hintId ? { ...hint, missionId, trigger } : hint)),
      updatedAt: FieldValue.serverTimestamp(),
      expiresAt,
    });
  });
  return { hintId };
};
