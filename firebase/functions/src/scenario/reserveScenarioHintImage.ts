import { FieldValue } from "firebase-admin/firestore";
import { Action } from "../core/actions";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db } from "../core/firestore";
import { validateHintId } from "../game/hint";
import {
  nextExpiresAt,
  hintsOf,
  pendingHintImagesOf,
  readOwnedScenario,
  SCENARIO_HINTS_LIMIT,
  scenarioOf,
  validateScenarioId,
} from "./scenario";

/**
 * Reserves the id of an image hint of a scenario of the user who calls, before the app sends the
 * image: the Storage rules take only the image of a reserved hint, and the reservation counts with
 * the hints of the scenario. Called again, a reservation is kept. Keeps the scenario 48 hours more.
 */
export const reserveScenarioHintImage: Action = async (request): Promise<{ hintId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const scenarioId = validateScenarioId(data.scenarioId);
  const hintId = validateHintId(data.hintId);

  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = await readOwnedScenario(transaction, scenarioId, uid, nowMs);
    const expiresAt = await nextExpiresAt(transaction, uid, nowMs, scenario);
    const hints = hintsOf(scenario);
    const pending = pendingHintImagesOf(scenario);
    if (pending.includes(hintId) || hints.some((hint) => hint.id === hintId)) return;
    if (hints.length + pending.length >= SCENARIO_HINTS_LIMIT) {
      throw failure("resource-exhausted", "TOO_MANY_HINTS", `A scenario prepares ${SCENARIO_HINTS_LIMIT} hints at most`);
    }
    transaction.update(scenarioOf(scenarioId), {
      pendingHintImages: FieldValue.arrayUnion(hintId),
      updatedAt: FieldValue.serverTimestamp(),
      expiresAt,
    });
  });
  return { hintId };
};
