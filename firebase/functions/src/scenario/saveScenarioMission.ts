import { FieldValue } from "firebase-admin/firestore";
import { Action } from "../core/actions";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db } from "../core/firestore";
import { MISSIONS_PER_GAME_LIMIT, MissionTrigger, validateMission, validateMissionId, withQrTokens } from "../game/mission";
import { nextExpiresAt, missionsOf, readOwnedScenario, scenarioOf, validateScenarioId } from "./scenario";

/**
 * Creates or changes a mission of a scenario of the user who calls, checked as the mission of a game:
 * a game created from the scenario takes it as it is. A new mission goes last. Keeps the scenario 48
 * hours more.
 */
export const saveScenarioMission: Action = async (request): Promise<{ missionId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const scenarioId = validateScenarioId(data.scenarioId);
  const missionId = validateMissionId(data.missionId);

  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = await readOwnedScenario(transaction, scenarioId, uid, nowMs);
    const expiresAt = await nextExpiresAt(transaction, uid, nowMs, scenario);
    const missions = missionsOf(scenario);
    const index = missions.findIndex((mission) => mission.id === missionId);
    if (index < 0 && missions.length >= MISSIONS_PER_GAME_LIMIT) {
      throw failure("resource-exhausted", "TOO_MANY_MISSIONS", `A scenario has ${MISSIONS_PER_GAME_LIMIT} missions at most`);
    }
    const otherTriggers = new Map<string, MissionTrigger>(
      missions.filter((mission) => mission.id !== missionId).map((mission) => [mission.id, mission.trigger as MissionTrigger]),
    );
    const mission = { id: missionId, ...withQrTokens(validateMission(data, missionId, otherTriggers), index < 0 ? undefined : missions[index]) };
    const saved = index < 0 ? [...missions, mission] : missions.map((other, position) => (position === index ? mission : other));
    transaction.update(scenarioOf(scenarioId), {
      missions: saved,
      updatedAt: FieldValue.serverTimestamp(),
      expiresAt,
    });
  });
  return { missionId };
};
