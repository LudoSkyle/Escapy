import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { db } from "../core/firestore";
import { scenarioOf, validateScenarioId } from "./scenario";

/**
 * Deletes a scenario of the user who calls; the games created from it keep their copy. Safe to call
 * again: a scenario already gone, expired or another user's is no error and stays as it is.
 */
export const deleteScenario = onCall(async (request): Promise<{ deleted: true }> => {
  const uid = requireUid(request);
  const scenarioId = validateScenarioId(requestData(request).scenarioId);
  await db().runTransaction(async (transaction) => {
    const scenario = scenarioOf(scenarioId);
    const existing = (await transaction.get(scenario)).data();
    if (existing?.ownerId === uid) transaction.delete(scenario);
  });
  return { deleted: true };
});
