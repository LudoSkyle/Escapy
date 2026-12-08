import { FieldValue } from "firebase-admin/firestore";
import { Action } from "../core/actions";
import { requestData, requireUid } from "../core/auth";
import { db } from "../core/firestore";
import { bucket } from "../core/storage";
import { HINT_IMAGE_MAX_BYTES } from "../game/hint";
import { nextExpiresAt, hintsOf, pendingHintImagesOf, readOwnedScenario, scenarioHintImagePath, scenarioOf, validateScenarioId } from "./scenario";

/**
 * Ends the import of a scenario of the user who calls, once the app sent the images of its hints:
 * each image found in Storage is confirmed, and an image hint whose image never came is dropped, so
 * that no game is made with it. A reservation of the editor, with no hint yet, is left as it is.
 * Safe to call again. Keeps the scenario 48 hours more.
 */
export const completeScenarioImport: Action = async (request): Promise<{ scenarioId: string; missingHintIds: string[] }> => {
  const uid = requireUid(request);
  const scenarioId = validateScenarioId(requestData(request).scenarioId);

  const missingHintIds = await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = await readOwnedScenario(transaction, scenarioId, uid, nowMs);
    const expiresAt = await nextExpiresAt(transaction, uid, nowMs, scenario);
    const hints = hintsOf(scenario);
    const pending = pendingHintImagesOf(scenario);
    const imported = pending.filter((hintId) => hints.some((hint) => hint.id === hintId && hint.hasImage));
    if (imported.length === 0) return [];
    const missing: string[] = [];
    for (const hintId of imported) {
      const file = bucket().file(scenarioHintImagePath(scenarioId, hintId));
      const [exists] = await file.exists();
      const [metadata] = exists ? await file.getMetadata() : [null];
      if (!metadata || Number(metadata.size) > HINT_IMAGE_MAX_BYTES || metadata.contentType !== "image/jpeg") {
        missing.push(hintId);
      }
    }
    transaction.update(scenarioOf(scenarioId), {
      hints: hints.filter((hint) => !missing.includes(hint.id)),
      pendingHintImages: FieldValue.arrayRemove(...imported),
      updatedAt: FieldValue.serverTimestamp(),
      expiresAt,
    });
    return missing;
  });
  return { scenarioId, missingHintIds };
};
