import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { deleteFile } from "../core/storage";
import { validateGameId } from "./game";
import { FieldValue } from "firebase-admin/firestore";
import { hintImagePath, hintOf, PENDING_HINT_IMAGES, validateHintId } from "./hint";
import { onGame } from "./timer";

/**
 * Removes a hint sent by mistake, for the game master, whatever the state of the game: the players
 * no longer see it, and its image goes with it. Safe to call again: a hint already removed is no
 * error.
 */
export const deleteHint = onCall(async (request): Promise<{ deleted: true }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const hintId = validateHintId(data.hintId);
  const gameId = validateGameId(data.gameId);

  await onGame(uid, gameId, true, ({ transaction, game }) => {
    transaction.delete(hintOf(game, hintId));
    transaction.update(game, { [PENDING_HINT_IMAGES]: FieldValue.arrayRemove(hintId) });
  });
  // The document first: the players stop seeing the hint before its image goes
  await deleteFile(hintImagePath(gameId, hintId));
  return { deleted: true };
});
