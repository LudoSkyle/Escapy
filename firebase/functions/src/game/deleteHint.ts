import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { hintOf, validateHintId } from "./hint";
import { onGame } from "./timer";

/**
 * Removes a hint sent by mistake, for the game master, whatever the state of the game: the players
 * no longer see it. Safe to call again: a hint already removed is no error.
 */
export const deleteHint = onCall(async (request): Promise<{ deleted: true }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const hintId = validateHintId(data.hintId);

  await onGame(uid, data.gameId, true, ({ transaction, game }) => {
    transaction.delete(hintOf(game, hintId));
  });
  return { deleted: true };
});
