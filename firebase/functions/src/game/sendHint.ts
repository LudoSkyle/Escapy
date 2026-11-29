import { FieldValue } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { hintOf, HINTS_PER_GAME_LIMIT, HintType, validateHintId, validateHintText } from "./hint";
import { onGame, requireStarted } from "./timer";

/**
 * Sends a hint to the players of a started game, running or paused, for its game master. The app
 * chooses the id: sent again, a hint is sent once.
 */
export const sendHint = onCall(async (request): Promise<{ hintId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const hintId = validateHintId(data.hintId);
  const text = validateHintText(data.text);

  const outcome = await onGame(uid, data.gameId, true, async ({ transaction, game, data: current }) => {
    if (current.status === "FINISHED") return "FINISHED";
    requireStarted(current);
    const hint = hintOf(game, hintId);
    // Read before any write: a hint sent again is already there
    if ((await transaction.get(hint)).exists) return "SENT";
    const count = (current.hintCount as number | undefined) ?? 0;
    if (count >= HINTS_PER_GAME_LIMIT) {
      throw failure("resource-exhausted", "TOO_MANY_HINTS", `A game has ${HINTS_PER_GAME_LIMIT} hints at most`);
    }
    const type: HintType = "TEXT";
    transaction.create(hint, { type, text, sentAt: FieldValue.serverTimestamp() });
    transaction.update(game, { hintCount: count + 1 });
    return "SENT";
  });

  if (outcome === "FINISHED") {
    throw failure("failed-precondition", "GAME_FINISHED", "The game is over");
  }
  return { hintId };
});
