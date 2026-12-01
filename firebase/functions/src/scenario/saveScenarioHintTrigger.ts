import { FieldValue } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db } from "../core/firestore";
import { validateHintId } from "../game/hint";
import { validateHintTrigger } from "../game/hintTrigger";
import { expiresAtFrom, hintsOf, missionsOf, readOwnedScenario, scenarioOf, validateScenarioId } from "./scenario";

/**
 * Sets what sends a hint of a scenario of the user who calls on its own, in the games made from it:
 * minutes of play, minutes before the end, a mission of the scenario solved, or nothing (`trigger`
 * null), the game master sending it by hand. Safe to call again. Keeps the scenario 48 hours more.
 */
export const saveScenarioHintTrigger = onCall(async (request): Promise<{ hintId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const scenarioId = validateScenarioId(data.scenarioId);
  const hintId = validateHintId(data.hintId);

  await db().runTransaction(async (transaction) => {
    const nowMs = Date.now();
    const scenario = await readOwnedScenario(transaction, scenarioId, uid, nowMs);
    const hints = hintsOf(scenario);
    if (!hints.some((hint) => hint.id === hintId)) {
      throw failure("not-found", "HINT_NOT_FOUND", "No hint of this scenario has this id");
    }
    const trigger = validateHintTrigger(data.trigger, missionsOf(scenario).map((mission) => mission.id));
    transaction.update(scenarioOf(scenarioId), {
      hints: hints.map((hint) => (hint.id === hintId ? { ...hint, trigger } : hint)),
      updatedAt: FieldValue.serverTimestamp(),
      expiresAt: expiresAtFrom(nowMs),
    });
  });
  return { hintId };
});
