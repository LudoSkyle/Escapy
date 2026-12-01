import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { deleteFile } from "../core/storage";
import { validateGameId } from "./game";
import { FieldValue } from "firebase-admin/firestore";
import { hintImagePath, hintOf, PENDING_HINT_IMAGES, SENT_HINT_COUNT, sentHintCountOf, validateHintId } from "./hint";
import { onGame } from "./timer";

/**
 * Removes a hint sent by mistake, for the game master, whatever the state of the game: the players
 * no longer see it, and its image goes with it; it is given back to the limit of hints of the game.
 * Safe to call again: a hint already removed is no error.
 */
export const deleteHint = onCall(async (request): Promise<{ deleted: true }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const hintId = validateHintId(data.hintId);
  const gameId = validateGameId(data.gameId);

  await onGame(uid, gameId, true, async ({ transaction, game, data: current }) => {
    // A hint removed is given back to the limit of the game; one already removed, or only reserved, not
    const sent = await transaction.get(hintOf(game, hintId));
    transaction.delete(hintOf(game, hintId));
    transaction.update(game, {
      [PENDING_HINT_IMAGES]: FieldValue.arrayRemove(hintId),
      ...(sent.exists ? { [SENT_HINT_COUNT]: Math.max(0, sentHintCountOf(current) - 1) } : {}),
    });
  });
  // The document first: the players stop seeing the hint before its image goes
  await deleteFile(hintImagePath(gameId, hintId));
  return { deleted: true };
});
