import { DocumentData, DocumentReference } from "firebase-admin/firestore";
import { failure } from "../core/errors";

/** The hints sent to the players of a game: what they read, never written by a client. */
export const HINTS = "hints";

/** What a hint holds: a text, or an image with a text that may be empty. An app ignores a kind it does not know. */
export type HintType = "TEXT" | "IMAGE";

/**
 * The field of a game listing the hints whose image the game master may send, reserved by the server:
 * the Storage rules read it in the game itself, for they read two documents at most.
 */
export const PENDING_HINT_IMAGES = "pendingHintImages";

/** The largest image of a hint, as the Storage rules allow it: the app sends it compressed, far smaller. */
export const HINT_IMAGE_MAX_BYTES = 3 * 1024 * 1024;

export const HINT_TEXT_MAX_LENGTH = 1000;

/** The hints a game master sends in a game at most, removed ones included: each one is a document. */
export const HINTS_PER_GAME_LIMIT = 100;

/**
 * The hints a game may send at most, chosen by its game master (`hintLimit`, none by default), and the
 * hints it sent and kept (`sentHintCount`, a hint removed given back): the players read both. Every
 * hint sent counts, by hand, prepared or on its own.
 */
export const HINT_LIMIT = "hintLimit";
export const SENT_HINT_COUNT = "sentHintCount";
export const HINT_LIMIT_MIN = 1;
export const HINT_LIMIT_MAX = 20;

/** The limit of hints as sent by the app: none (null), or 1 to 20. */
export function validateHintLimit(raw: unknown): number | null {
  if (raw === null) return null;
  if (typeof raw !== "number" || !Number.isInteger(raw) || raw < HINT_LIMIT_MIN || raw > HINT_LIMIT_MAX) {
    throw failure("invalid-argument", "HINT_INVALID", `The limit of hints is none or ${HINT_LIMIT_MIN} to ${HINT_LIMIT_MAX}`);
  }
  return raw;
}

/** The hints a game sent and kept. */
export function sentHintCountOf(game: DocumentData): number {
  return (game[SENT_HINT_COUNT] as number | undefined) ?? 0;
}

/** Whether a game reached the limit its game master chose: it sends no more hint. */
export function isHintLimitReached(game: DocumentData): boolean {
  const limit = game[HINT_LIMIT] as number | null | undefined;
  return limit != null && sentHintCountOf(game) >= limit;
}

/** Refuses a hint once a game reached the limit its game master chose. */
export function requireUnderHintLimit(game: DocumentData): void {
  if (isHintLimitReached(game)) {
    throw failure("failed-precondition", "HINT_LIMIT_REACHED", "The game sent all the hints its game master allowed");
  }
}

export function hintOf(game: DocumentReference, hintId: string): DocumentReference {
  return game.collection(HINTS).doc(hintId);
}

/** The hints prepared in the scenario of a game, read by its game master only, until sent. */
export const PREPARED_HINTS = "preparedHints";

export function preparedHintOf(game: DocumentReference, hintId: string): DocumentReference {
  return game.collection(PREPARED_HINTS).doc(hintId);
}

/** Where the image of a hint is, in Storage: from the ids, never from what a client sends. */
export function hintImagePath(gameId: string, hintId: string): string {
  return `games/${gameId}/hints/${hintId}.jpg`;
}

/** Everything a game keeps in Storage, its trailing slash included: no other game shares it. */
export function gameFilesPrefix(gameId: string): string {
  return `games/${gameId}/`;
}

/** The id of a hint, chosen by the app so that a hint sent again is sent once. */
export function validateHintId(raw: unknown): string {
  if (typeof raw !== "string" || !/^[A-Za-z0-9_-]{1,64}$/u.test(raw)) {
    throw failure("invalid-argument", "INVALID_REQUEST", "The hint id is 1 to 64 letters, digits, - or _");
  }
  return raw;
}

/**
 * The mission a prepared hint helps with, as sent by the app: none (null or absent), or one of
 * [missionIds]. The hints of a mission are its tiers, in their order.
 */
export function validateHintMission(raw: unknown, missionIds: string[]): string | null {
  if (raw === null || raw === undefined) return null;
  if (typeof raw !== "string" || !missionIds.includes(raw)) {
    throw failure("invalid-argument", "HINT_INVALID", "A hint helps with a mission of the scenario");
  }
  return raw;
}

/** The text of a hint: 1 to 1000 characters once trimmed, its lines kept; 0 for the caption of an image. */
export function validateHintText(raw: unknown, allowEmpty = false): string {
  if (typeof raw !== "string") {
    throw failure("invalid-argument", "HINT_INVALID", "The text of a hint is a string");
  }
  const text = raw.normalize("NFC").trim();
  const length = [...text].length;
  if ((length === 0 && !allowEmpty) || length > HINT_TEXT_MAX_LENGTH) {
    throw failure("invalid-argument", "HINT_INVALID", `A hint has 1 to ${HINT_TEXT_MAX_LENGTH} characters`);
  }
  return text;
}
