import { randomBytes } from "node:crypto";
import { DocumentData } from "firebase-admin/firestore";
import { failure } from "../core/errors";

/**
 * How a player solves a mission: digits of a fixed length, a word or a sentence typed, or a QR code
 * the game master printed and hid, found and scanned.
 */
export type MissionType = "CODE" | "TEXT" | "QR";

/**
 * What makes a mission visible to the players: the game master, the start, another mission solved,
 * one of its keywords written in the chat by a player, or a QR code of its own scanned by a player.
 */
export type MissionTrigger =
  | { type: "MANUAL" }
  | { type: "ON_START" }
  | { type: "AFTER_MISSION"; missionId: string }
  | { type: "CHAT_KEYWORD"; keywords: string[] }
  | { type: "QR_SCAN" };

/**
 * Locked, a mission does not exist for the players; active, they solve it; solved, it is done;
 * closed, its attempts ran out: it can no longer be solved, and the story goes on without it.
 */
export type MissionState = "LOCKED" | "ACTIVE" | "SOLVED" | "CLOSED";

export const MISSION_TITLE_MAX_LENGTH = 60;
export const MISSION_STATEMENT_MAX_LENGTH = 1000;
export const MISSION_ANSWERS_MAX = 10;
export const TEXT_ANSWER_MAX_LENGTH = 100;
export const CODE_LENGTH_MIN = 3;
export const CODE_LENGTH_MAX = 6;
export const KEYWORDS_MAX = 10;
export const KEYWORD_MAX_LENGTH = 50;
/** The longest answer a player may send, whatever the mission: more is no answer. */
export const SUBMITTED_ANSWER_MAX_LENGTH = 200;

/** The missions of a game at most: every action on a mission reads them all, in its transaction. */
export const MISSIONS_PER_GAME_LIMIT = 30;

/** The answers all the players together may send to one mission over the last minute, against guessing. */
export const ANSWERS_PER_MINUTE = 10;

/** The attempts a mission may allow, when it has a limit: none by default. */
export const MISSION_ATTEMPTS_MIN = 1;
export const MISSION_ATTEMPTS_MAX = 10;

/** A mission as the game master writes it. */
export interface MissionDefinition {
  title: string;
  statement: string;
  type: MissionType;
  answers: string[];
  // The number of digits of a code, null for a text
  codeLength: number | null;
  trigger: MissionTrigger;
  isFinal: boolean;
  // The wrong answers it takes at most before it closes, null for no limit: never on a final
  // mission, which the story needs, nor on a QR code mission, whose scans are not counted
  maxAttempts: number | null;
}

const CODE_PATTERN = /^[0-9]+$/u;

function invalid(message: string): never {
  throw failure("invalid-argument", "MISSION_INVALID", message);
}

function cleanLine(raw: unknown, maxLength: number, what: string, allowEmpty: boolean): string {
  if (typeof raw !== "string") invalid(`The ${what} must be a string`);
  const text = raw.normalize("NFC").trim();
  const length = [...text].length;
  if ((!allowEmpty && length === 0) || length > maxLength) {
    invalid(`The ${what} has ${allowEmpty ? 0 : 1} to ${maxLength} characters`);
  }
  return text;
}

/**
 * A mission as sent by the app, checked. [otherTriggers] are the triggers of the other missions of
 * the game, by id: a mission after another must follow one that exists, and never itself, even
 * through others.
 */
export function validateMission(
  raw: Record<string, unknown>,
  missionId: string,
  otherTriggers: Map<string, MissionTrigger>,
): MissionDefinition {
  const title = cleanLine(raw.title, MISSION_TITLE_MAX_LENGTH, "title", false).replace(/\s+/gu, " ");
  const statement = cleanLine(raw.statement ?? "", MISSION_STATEMENT_MAX_LENGTH, "statement", true);
  const type = raw.type;
  if (type !== "CODE" && type !== "TEXT" && type !== "QR") invalid("The type is CODE, TEXT or QR");
  // A QR code mission has no answer to type: its code is the server's
  const answersMin = type === "QR" ? 0 : 1;
  const answersMax = type === "QR" ? 0 : MISSION_ANSWERS_MAX;
  const rawAnswers = raw.answers ?? [];
  if (!Array.isArray(rawAnswers) || rawAnswers.length < answersMin || rawAnswers.length > answersMax) {
    invalid(type === "QR" ? "A QR code mission has no answer" : `A mission has 1 to ${MISSION_ANSWERS_MAX} answers`);
  }

  let answers: string[];
  let codeLength: number | null = null;
  if (type === "QR") {
    answers = [];
  } else if (type === "CODE") {
    answers = (raw.answers as unknown[]).map((answer) => {
      if (typeof answer !== "string" || !CODE_PATTERN.test(answer)) invalid("A code is made of digits");
      return answer;
    });
    codeLength = answers[0].length;
    if (codeLength < CODE_LENGTH_MIN || codeLength > CODE_LENGTH_MAX || answers.some((answer) => answer.length !== codeLength)) {
      invalid(`The codes have the same length, from ${CODE_LENGTH_MIN} to ${CODE_LENGTH_MAX} digits`);
    }
  } else {
    answers = (raw.answers as unknown[]).map((answer) => cleanLine(answer, TEXT_ANSWER_MAX_LENGTH, "answer", false));
    if (answers.some((answer) => normalizeText(answer).length === 0)) invalid("An answer has letters or digits");
  }

  const trigger = validateTrigger(raw.trigger, missionId, otherTriggers);
  if (typeof raw.isFinal !== "boolean") invalid("isFinal is a boolean");
  const maxAttempts = validateMaxAttempts(raw.maxAttempts, type, raw.isFinal);

  return { title, statement, type, answers: [...new Set(answers)], codeLength, trigger, isFinal: raw.isFinal, maxAttempts };
}

/** The limit of attempts of a mission: left out or null, there is none, as for a mission written before. */
function validateMaxAttempts(raw: unknown, type: MissionType, isFinal: boolean): number | null {
  if (raw === undefined || raw === null) return null;
  if (typeof raw !== "number" || !Number.isInteger(raw) || raw < MISSION_ATTEMPTS_MIN || raw > MISSION_ATTEMPTS_MAX) {
    invalid(`The limit of attempts is none or ${MISSION_ATTEMPTS_MIN} to ${MISSION_ATTEMPTS_MAX}`);
  }
  if (isFinal) invalid("A final mission has no limit of attempts: the story needs it");
  if (type === "QR") invalid("A QR code mission has no limit of attempts: its scans are not counted");
  return raw;
}

function validateTrigger(raw: unknown, missionId: string, otherTriggers: Map<string, MissionTrigger>): MissionTrigger {
  const trigger = raw as Record<string, unknown> | null;
  switch (trigger?.type) {
    case "MANUAL":
      return { type: "MANUAL" };
    case "ON_START":
      return { type: "ON_START" };
    case "QR_SCAN":
      return { type: "QR_SCAN" };
    case "CHAT_KEYWORD": {
      const keywords = trigger.keywords;
      if (!Array.isArray(keywords) || keywords.length === 0 || keywords.length > KEYWORDS_MAX) {
        invalid(`A chat trigger has 1 to ${KEYWORDS_MAX} keywords`);
      }
      const cleaned = (keywords as unknown[]).map((keyword) => cleanLine(keyword, KEYWORD_MAX_LENGTH, "keyword", false));
      if (cleaned.some((keyword) => keywordWords(keyword).length === 0)) invalid("A keyword has letters or digits");
      return { type: "CHAT_KEYWORD", keywords: [...new Set(cleaned)] };
    }
    case "AFTER_MISSION": {
      const target = trigger.missionId;
      if (typeof target !== "string" || !otherTriggers.has(target) || target === missionId) {
        invalid("A mission follows another mission of the game");
      }
      // Up the chain from the target: reaching this mission would make a circle nobody unlocks
      let current: string | undefined = target;
      const seen = new Set<string>();
      while (current !== undefined && !seen.has(current)) {
        if (current === missionId) invalid("A mission cannot follow itself, even through others");
        seen.add(current);
        const next = otherTriggers.get(current);
        current = next?.type === "AFTER_MISSION" ? next.missionId : undefined;
      }
      return { type: "AFTER_MISSION", missionId: target };
    }
    default:
      return invalid("The trigger is MANUAL, ON_START, AFTER_MISSION, CHAT_KEYWORD or QR_SCAN");
  }
}

/**
 * A text as compared: without case, accents nor punctuation marks around words, typographic
 * apostrophes and ligatures folded, spaces reduced. "L’Œuvre  d'Été" reads "l'oeuvre d'ete".
 */
export function normalizeText(text: string): string {
  return text
    .normalize("NFD")
    .replace(/\p{M}/gu, "")
    .replace(/[’‘`´]/gu, "'")
    .replace(/œ/gu, "oe")
    .replace(/Œ/gu, "OE")
    .replace(/æ/gu, "ae")
    .replace(/Æ/gu, "AE")
    .toLowerCase()
    .replace(/[.,;:!?"«»()]/gu, " ")
    .replace(/\s+/gu, " ")
    .trim();
}

/**
 * Whether [answer] solves a mission: a code exactly, as a string (leading zeros count), a text once
 * normalized.
 */
export function isCorrectAnswer(mission: Pick<MissionDefinition, "type" | "answers">, answer: string): boolean {
  if (mission.type === "CODE") {
    return mission.answers.includes(answer.trim());
  }
  const normalized = normalizeText(answer);
  return normalized.length > 0 && mission.answers.some((expected) => normalizeText(expected) === normalized);
}

/**
 * A text as words, for the keywords of the chat: normalized as an answer, then anything neither a
 * letter nor a digit apart, so that "l'escalier", "escalier…" and "escalier/cave" hold the word
 * "escalier", whatever the keyboard put around it.
 */
function keywordWords(text: string): string {
  return normalizeText(text).replace(/[^\p{L}\p{N}]+/gu, " ").trim();
}

/**
 * The first of [keywords] written in [message], as whole words: "escalier" is in "Sous l'escalier !",
 * "porte" is not in "peu importe". A keyword of several words is found as written, in that order.
 */
export function keywordFound(message: string, keywords: string[]): string | null {
  const words = ` ${keywordWords(message)} `;
  return keywords.find((keyword) => {
    const wanted = keywordWords(keyword);
    return wanted.length > 0 && words.includes(` ${wanted} `);
  }) ?? null;
}

/** Whether [trigger] makes its mission follow [missionId]: deleting that one frees it, to be unlocked by hand. */
export function follows(trigger: unknown, missionId: string): boolean {
  const value = trigger as { type?: unknown; missionId?: unknown } | null | undefined;
  return value?.type === "AFTER_MISSION" && value.missionId === missionId;
}

/** The id of a mission, chosen by the app so that a creation sent again creates nothing twice. */
/**
 * What a QR code of a mission holds: this prefix, then the code of the mission, made by the server.
 * No game in it: a code printed for a scenario works in every game made from it.
 */
export const QR_CODE_PREFIX = "ESCAPY-MISSION:";

// 16 characters of base 32, 80 bits: a code is not to be guessed, scanning needs no counting of tries
const QR_TOKEN_BYTES = 10;
const BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

/** A new code for a QR code of a mission. */
export function newQrToken(): string {
  const bytes = randomBytes(QR_TOKEN_BYTES);
  let bits = 0;
  let value = 0;
  let token = "";
  for (const byte of bytes) {
    value = (value << 8) | byte;
    bits += 8;
    while (bits >= 5) {
      token += BASE32[(value >>> (bits - 5)) & 31];
      bits -= 5;
    }
  }
  return token;
}

/** The code a scanned QR code holds, or null when it is no QR code of a mission. */
export function qrTokenOf(scanned: unknown): string | null {
  if (typeof scanned !== "string" || !scanned.startsWith(QR_CODE_PREFIX)) return null;
  const token = scanned.slice(QR_CODE_PREFIX.length);
  return isQrToken(token) ? token : null;
}

/** Whether [raw] is the code of a QR code of a mission, as newQrToken() makes them. */
export function isQrToken(raw: unknown): raw is string {
  return typeof raw === "string" && /^[A-Z2-7]{16}$/u.test(raw);
}

/**
 * The codes of the QR codes of a mission, kept from its previous version, or made the first time it
 * needs one: a code printed and hidden still works after a change of the mission, of its type or its
 * trigger included. [solveQrToken] solves a QR code mission; [unlockQrToken] unlocks a mission
 * triggered by a QR code.
 */
export function withQrTokens(definition: MissionDefinition, previous: DocumentData | undefined): MissionDefinition & DocumentData {
  const solveQrToken = (previous?.solveQrToken as string | undefined) ?? (definition.type === "QR" ? newQrToken() : null);
  const unlockQrToken = (previous?.unlockQrToken as string | undefined) ?? (definition.trigger.type === "QR_SCAN" ? newQrToken() : null);
  return { ...definition, solveQrToken, unlockQrToken };
}

export function validateMissionId(raw: unknown): string {
  if (typeof raw !== "string" || !/^[A-Za-z0-9_-]{1,64}$/u.test(raw)) {
    throw failure("invalid-argument", "INVALID_REQUEST", "The mission id is 1 to 64 letters, digits, - or _");
  }
  return raw;
}
