import { FieldValue } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { hintOf, hintUploadOf, HINTS_PER_GAME_LIMIT, validateHintId } from "./hint";
import { onGame, requireStarted } from "./timer";

/**
 * Reserves the id of an image hint, for the game master of a started game, before the app sends
 * the image: the Storage rules take only the image of a reserved hint, and the reservation counts
 * with the hints of the game, so a game cannot fill the bucket. Called again, a reservation is kept.
 */
export const reserveHintImage = onCall(async (request): Promise<{ hintId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const hintId = validateHintId(data.hintId);

  const outcome = await onGame(uid, data.gameId, true, async ({ transaction, game, data: current }) => {
    if (current.status === "FINISHED") return "FINISHED";
    requireStarted(current);
    const upload = hintUploadOf(game, hintId);
    // Reads first: a reservation made, or a hint already sent, is kept as it is
    const [reserved, sent] = await Promise.all([transaction.get(upload), transaction.get(hintOf(game, hintId))]);
    if (reserved.exists || sent.exists) return "RESERVED";
    const count = (current.hintCount as number | undefined) ?? 0;
    if (count >= HINTS_PER_GAME_LIMIT) {
      throw failure("resource-exhausted", "TOO_MANY_HINTS", `A game has ${HINTS_PER_GAME_LIMIT} hints at most`);
    }
    transaction.create(upload, { createdAt: FieldValue.serverTimestamp() });
    transaction.update(game, { hintCount: count + 1 });
    return "RESERVED";
  });

  if (outcome === "FINISHED") {
    throw failure("failed-precondition", "GAME_FINISHED", "The game is over");
  }
  return { hintId };
});
