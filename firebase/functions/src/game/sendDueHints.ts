import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { db, GAMES } from "../core/firestore";
import { validateGameId } from "./game";
import { sendDueHints as sendDue } from "./hintTrigger";

/**
 * Sends the prepared hints of a game whose trigger happened, for its game master: their app calls it
 * when a trigger of time comes, by its estimate of the server's clock, sooner than the planned
 * function would. The server decides by its own clock: a trigger not come yet sends nothing.
 */
export const sendDueHints = onCall(async (request): Promise<{ sentHintIds: string[] }> => {
  const uid = requireUid(request);
  const game = db().collection(GAMES).doc(validateGameId(requestData(request).gameId));
  const snapshot = await game.get();
  if (!snapshot.exists) {
    throw failure("not-found", "GAME_NOT_FOUND", "The game was deleted");
  }
  if (snapshot.data()!.masterId !== uid) {
    throw failure("permission-denied", "NOT_GAME_MASTER", "Only the game master sends the hints");
  }
  return { sentHintIds: await sendDue(game) };
});
