import { FieldValue } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { bucket } from "../core/storage";
import { validateGameId } from "./game";
import {
  HINT_IMAGE_MAX_BYTES,
  hintImagePath,
  hintOf,
  HINTS_PER_GAME_LIMIT,
  HintType,
  PENDING_HINT_IMAGES,
  requireUnderHintLimit,
  SENT_HINT_COUNT,
  sentHintCountOf,
  validateHintId,
  validateHintText,
} from "./hint";
import { onGame, requireStarted } from "./timer";

/**
 * Sends a hint to the players of a started game, running or paused, for its game master: a text, or
 * an image already sent to Storage under its reserved id (reserveHintImage), with a text that may be
 * empty. The app chooses the id: sent again, a hint is sent once. Refused once the game reached the
 * limit of hints its game master chose.
 */
export const sendHint = onCall(async (request): Promise<{ hintId: string }> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const hintId = validateHintId(data.hintId);
  const hasImage = data.hasImage === true;
  const text = validateHintText(data.text ?? "", hasImage);
  const gameId = validateGameId(data.gameId);
  const imagePath = hasImage ? hintImagePath(gameId, hintId) : null;

  const outcome = await onGame(uid, gameId, true, async ({ transaction, game, data: current }) => {
    if (current.status === "FINISHED") return "FINISHED";
    requireStarted(current);
    const hint = hintOf(game, hintId);
    // Read before any write: a hint sent again is already there
    const sent = await transaction.get(hint);
    if (sent.exists) return "SENT";
    requireUnderHintLimit(current);
    const counted = { [SENT_HINT_COUNT]: sentHintCountOf(current) + 1 };

    let type: HintType = "TEXT";
    if (imagePath !== null) {
      // An image hint was counted when reserved, and its image is in Storage, as the rules let it be
      if (!((current[PENDING_HINT_IMAGES] as string[] | undefined) ?? []).includes(hintId)) {
        throw failure("failed-precondition", "HINT_IMAGE_MISSING", "The image of this hint was not reserved");
      }
      const [exists] = await bucket().file(imagePath).exists();
      const [metadata] = exists ? await bucket().file(imagePath).getMetadata() : [null];
      if (!metadata || Number(metadata.size) > HINT_IMAGE_MAX_BYTES || metadata.contentType !== "image/jpeg") {
        throw failure("failed-precondition", "HINT_IMAGE_MISSING", "The image of this hint is not in Storage");
      }
      type = "IMAGE";
      transaction.update(game, { ...counted, [PENDING_HINT_IMAGES]: FieldValue.arrayRemove(hintId) });
    } else {
      const count = (current.hintCount as number | undefined) ?? 0;
      if (count >= HINTS_PER_GAME_LIMIT) {
        throw failure("resource-exhausted", "TOO_MANY_HINTS", `A game has ${HINTS_PER_GAME_LIMIT} hints at most`);
      }
      transaction.update(game, { ...counted, hintCount: count + 1 });
    }
    transaction.create(hint, { type, text, imagePath, sentAt: FieldValue.serverTimestamp() });
    return "SENT";
  });

  if (outcome === "FINISHED") {
    throw failure("failed-precondition", "GAME_FINISHED", "The game is over");
  }
  return { hintId };
});
