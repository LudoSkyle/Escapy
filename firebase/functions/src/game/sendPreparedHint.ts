import { FieldValue } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { bucket } from "../core/storage";
import { validateGameId } from "./game";
import {
  hintImagePath,
  hintOf,
  HINTS_PER_GAME_LIMIT,
  HintType,
  preparedHintOf,
  requireUnderHintLimit,
  SENT_HINT_COUNT,
  sentHintCountOf,
  validateHintId,
} from "./hint";
import { onGame, requireStarted } from "./timer";

/**
 * Sends a hint prepared in the scenario of a game, in one gesture, for its game master: the players
 * read it, its image once sent. It keeps its id: sent again, it is sent once. Counted with the hints
 * of the game, and refused once the game reached the limit of hints its game master chose.
 */
export const sendPreparedHint = onCall(async (request): Promise<{ hintId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const gameId = validateGameId(data.gameId);
  const hintId = validateHintId(data.hintId);

  const outcome = await onGame(uid, gameId, true, async ({ transaction, game, data: current }) => {
    if (current.status === "FINISHED") return "FINISHED";
    requireStarted(current);
    const prepared = preparedHintOf(game, hintId);
    const hint = hintOf(game, hintId);
    const [preparedSnapshot, sent] = await Promise.all([transaction.get(prepared), transaction.get(hint)]);
    const preparedData = preparedSnapshot.data();
    if (!preparedData) {
      throw failure("not-found", "HINT_NOT_FOUND", "No hint of this game is prepared with this id");
    }
    if (sent.exists) return "SENT";
    requireUnderHintLimit(current);
    const count = (current.hintCount as number | undefined) ?? 0;
    if (count >= HINTS_PER_GAME_LIMIT) {
      throw failure("resource-exhausted", "TOO_MANY_HINTS", `A game has ${HINTS_PER_GAME_LIMIT} hints at most`);
    }
    const imagePath = preparedData.hasImage === true ? hintImagePath(gameId, hintId) : null;
    if (imagePath !== null && !(await bucket().file(imagePath).exists())[0]) {
      throw failure("failed-precondition", "HINT_IMAGE_MISSING", "The image of this hint is not in Storage");
    }
    const type: HintType = imagePath === null ? "TEXT" : "IMAGE";
    transaction.create(hint, { type, text: preparedData.text ?? "", imagePath, sentAt: FieldValue.serverTimestamp() });
    transaction.update(prepared, { sentAt: FieldValue.serverTimestamp() });
    transaction.update(game, { hintCount: count + 1, [SENT_HINT_COUNT]: sentHintCountOf(current) + 1 });
    return "SENT";
  });

  if (outcome === "FINISHED") {
    throw failure("failed-precondition", "GAME_FINISHED", "The game is over");
  }
  return { hintId };
});
