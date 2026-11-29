import { DocumentReference } from "firebase-admin/firestore";
import { failure } from "../core/errors";

/** The hints sent to the players of a game: what they read, never written by a client. */
export const HINTS = "hints";

/** What a hint holds: a text now; an image comes with lot 9b, and an app ignores a kind it does not know. */
export type HintType = "TEXT";

export const HINT_TEXT_MAX_LENGTH = 1000;

/** The hints a game master sends in a game at most, removed ones included: each one is a document. */
export const HINTS_PER_GAME_LIMIT = 100;

export function hintOf(game: DocumentReference, hintId: string): DocumentReference {
  return game.collection(HINTS).doc(hintId);
}

/** The id of a hint, chosen by the app so that a hint sent again is sent once. */
export function validateHintId(raw: unknown): string {
  if (typeof raw !== "string" || !/^[A-Za-z0-9_-]{1,64}$/u.test(raw)) {
    throw failure("invalid-argument", "INVALID_REQUEST", "The hint id is 1 to 64 letters, digits, - or _");
  }
  return raw;
}

/** The text of a hint: 1 to 1000 characters once trimmed, its lines kept. */
export function validateHintText(raw: unknown): string {
  if (typeof raw !== "string") {
    throw failure("invalid-argument", "HINT_INVALID", "The text of a hint is a string");
  }
  const text = raw.normalize("NFC").trim();
  const length = [...text].length;
  if (length === 0 || length > HINT_TEXT_MAX_LENGTH) {
    throw failure("invalid-argument", "HINT_INVALID", `A hint has 1 to ${HINT_TEXT_MAX_LENGTH} characters`);
  }
  return text;
}
