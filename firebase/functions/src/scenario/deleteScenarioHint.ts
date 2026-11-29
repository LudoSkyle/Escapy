import { FieldValue } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { db } from "../core/firestore";
import { deleteFile } from "../core/storage";
import { validateHintId } from "../game/hint";
import { expiresAtFrom, hintsOf, readOwnedScenario, scenarioHintImagePath, scenarioOf, validateScenarioId } from "./scenario";

/**
 * Removes a hint of a scenario of the user who calls, and its image; the games already created keep
 * their copy. Safe to call again. Keeps the scenario 48 hours more.
 */
export const deleteScenarioHint = onCall(async (request): Promise<{ deleted: true }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const scenarioId = validateScenarioId(data.scenarioId);
  const hintId = validateHintId(data.hintId);

  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = await readOwnedScenario(transaction, scenarioId, uid, nowMs);
    transaction.update(scenarioOf(scenarioId), {
      hints: hintsOf(scenario).filter((hint) => hint.id !== hintId),
      pendingHintImages: FieldValue.arrayRemove(hintId),
      updatedAt: FieldValue.serverTimestamp(),
      expiresAt: expiresAtFrom(nowMs),
    });
  });
  // The document first: the hint is gone before its image
  await deleteFile(scenarioHintImagePath(scenarioId, hintId));
  return { deleted: true };
});
