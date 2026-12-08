import { FieldValue } from "firebase-admin/firestore";
import { Action } from "../core/actions";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db } from "../core/firestore";
import { bucket } from "../core/storage";
import { HINT_IMAGE_MAX_BYTES, validateHintId, validateHintText } from "../game/hint";
import {
  nextExpiresAt,
  hintsOf,
  pendingHintImagesOf,
  readOwnedScenario,
  SCENARIO_HINTS_LIMIT,
  scenarioHintImagePath,
  scenarioOf,
  ScenarioHint,
  validateScenarioId,
} from "./scenario";

/**
 * Adds a hint to a scenario of the user who calls, or changes its text: a text, or (`hasImage`) the
 * image already sent under its reserved id, with a caption that may be empty. A new hint goes last.
 * Keeps the scenario 48 hours more.
 */
export const saveScenarioHint: Action = async (request): Promise<{ hintId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const scenarioId = validateScenarioId(data.scenarioId);
  const hintId = validateHintId(data.hintId);
  const hasImage = data.hasImage === true;
  const text = validateHintText(data.text ?? "", hasImage);
  const imagePath = scenarioHintImagePath(scenarioId, hintId);

  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = await readOwnedScenario(transaction, scenarioId, uid, nowMs);
    const expiresAt = await nextExpiresAt(transaction, uid, nowMs, scenario);
    const hints = hintsOf(scenario);
    const pending = pendingHintImagesOf(scenario);
    const existing = hints.find((hint) => hint.id === hintId);
    const change: Record<string, unknown> = { updatedAt: FieldValue.serverTimestamp(), expiresAt };

    if (existing) {
      // A hint keeps its image: only its text changes
      if (!existing.hasImage && text.length === 0) {
        throw failure("invalid-argument", "HINT_INVALID", "A text hint has 1 to 1000 characters");
      }
      change.hints = hints.map((hint) => (hint.id === hintId ? { ...hint, text } : hint));
    } else if (hasImage) {
      if (!pending.includes(hintId)) {
        throw failure("failed-precondition", "HINT_IMAGE_MISSING", "The image of this hint was not reserved");
      }
      const [exists] = await bucket().file(imagePath).exists();
      const [metadata] = exists ? await bucket().file(imagePath).getMetadata() : [null];
      if (!metadata || Number(metadata.size) > HINT_IMAGE_MAX_BYTES || metadata.contentType !== "image/jpeg") {
        throw failure("failed-precondition", "HINT_IMAGE_MISSING", "The image of this hint is not in Storage");
      }
      const hint: ScenarioHint = { id: hintId, text, hasImage: true };
      change.hints = [...hints, hint];
      change.pendingHintImages = FieldValue.arrayRemove(hintId);
    } else {
      if (hints.length + pending.length >= SCENARIO_HINTS_LIMIT) {
        throw failure("resource-exhausted", "TOO_MANY_HINTS", `A scenario prepares ${SCENARIO_HINTS_LIMIT} hints at most`);
      }
      const hint: ScenarioHint = { id: hintId, text, hasImage: false };
      change.hints = [...hints, hint];
    }
    transaction.update(scenarioOf(scenarioId), change);
  });
  return { hintId };
};
