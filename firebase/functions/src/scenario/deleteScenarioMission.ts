import { FieldValue } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { db } from "../core/firestore";
import { triggerFollows } from "../game/hintTrigger";
import { follows, validateMissionId } from "../game/mission";
import { expiresAtFrom, hintsOf, missionsOf, readOwnedScenario, scenarioOf, validateScenarioId } from "./scenario";

/**
 * Deletes a mission of a scenario of the user who calls; the missions that followed it are unlocked
 * by hand from then on, and the hints it sent are sent by hand. Safe to call again. Keeps the scenario 48 hours more.
 */
export const deleteScenarioMission = onCall(async (request): Promise<{ deleted: true }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const scenarioId = validateScenarioId(data.scenarioId);
  const missionId = validateMissionId(data.missionId);

  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = await readOwnedScenario(transaction, scenarioId, uid, nowMs);
    const missions = missionsOf(scenario);
    if (!missions.some((mission) => mission.id === missionId)) return;
    const kept = missions
      .filter((mission) => mission.id !== missionId)
      .map((mission) => (follows(mission.trigger, missionId) ? { ...mission, trigger: { type: "MANUAL" } } : mission));
    transaction.update(scenarioOf(scenarioId), {
      missions: kept,
      hints: hintsOf(scenario).map((hint) => (triggerFollows(hint.trigger, missionId) ? { ...hint, trigger: null } : hint)),
      updatedAt: FieldValue.serverTimestamp(),
      expiresAt: expiresAtFrom(nowMs),
    });
  });
  return { deleted: true };
});
