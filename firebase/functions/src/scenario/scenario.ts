import { DocumentData, DocumentReference, Timestamp, Transaction } from "firebase-admin/firestore";
import { failure } from "../core/errors";
import { db } from "../core/firestore";
import { readPremium } from "../core/premium";
import { HintTrigger } from "../game/hintTrigger";
import { AVATAR_COUNT } from "../profile/profile";

/**
 * scenarios/{scenarioId}: a game prepared ahead, read by its owner only. One document, missions and
 * answers included: the TTL of Firestore deletes a document alone, never its subcollections.
 */
export const SCENARIOS = "scenarios";

/** How long a scenario is kept after its last change: prepared one day, played the next. */
export const SCENARIO_LIFETIME_MS = 48 * 60 * 60 * 1000;

/**
 * The scenarios a user keeps at once, the expired ones apart, free or premium (ADR-0007). The free
 * limit drops to 2 with the purchase of the premium.
 */
export const FREE_SCENARIOS_PER_USER = 10;
export const PREMIUM_SCENARIOS_PER_USER = 10;

/**
 * The expiry of a scenario kept while its owner is premium: far ahead, so that the TTL never takes
 * it, and the scenarios a premium that ended has to count down are found by it.
 */
export const KEPT_WHILE_PREMIUM = Timestamp.fromMillis(Date.UTC(9999, 0, 1));

export const INTRO_MAX_LENGTH = 3000;

/** The hints a scenario prepares at most, reserved images included: each image is a file. */
export const SCENARIO_HINTS_LIMIT = 20;

/**
 * A hint prepared in a scenario: a text, or an image with a caption that may be empty, the mission it
 * helps with, if any (its hints are its tiers, in their order), and what sends it on its own in a
 * game, if anything.
 */
export interface ScenarioHint extends DocumentData {
  id: string;
  text: string;
  hasImage: boolean;
  missionId?: string | null;
  trigger?: HintTrigger | null;
}

/** Where the image of a hint of a scenario is, in Storage: from the ids, never from a client. */
export function scenarioHintImagePath(scenarioId: string, hintId: string): string {
  return `scenarios/${scenarioId}/hints/${hintId}.jpg`;
}

/** Everything a scenario keeps in Storage, its trailing slash included. */
export function scenarioFilesPrefix(scenarioId: string): string {
  return `scenarios/${scenarioId}/`;
}

/** The hints of a scenario, in their order. */
export function hintsOf(scenario: DocumentData): ScenarioHint[] {
  return (scenario.hints as ScenarioHint[] | undefined) ?? [];
}

/** The hints of a scenario whose image its owner may send, reserved by the server. */
export function pendingHintImagesOf(scenario: DocumentData): string[] {
  return (scenario.pendingHintImages as string[] | undefined) ?? [];
}

/** A mission of a scenario, its id kept when a game is created from it: a trigger names it. */
export interface ScenarioMission extends DocumentData {
  id: string;
}

export function scenarioOf(scenarioId: string): DocumentReference {
  return db().collection(SCENARIOS).doc(scenarioId);
}

/** The id of a scenario, chosen by the app so that a creation sent again creates nothing twice. */
export function validateScenarioId(raw: unknown): string {
  if (typeof raw !== "string" || !/^[A-Za-z0-9_-]{1,64}$/u.test(raw)) {
    throw failure("invalid-argument", "INVALID_REQUEST", "The scenario id is 1 to 64 letters, digits, - or _");
  }
  return raw;
}

/** The intro of a scenario, shown at the start of a game: 3000 characters at most, its lines kept, maybe empty. */
export function validateIntro(raw: unknown): string {
  return validateStoryText(raw, "intro");
}

/**
 * An epilogue of a scenario, shown at the end of a game, one for a victory and one for a defeat: as
 * long as an intro at most, its lines kept, maybe empty.
 */
export function validateEpilogue(raw: unknown): string {
  return validateStoryText(raw, "epilogue");
}

function validateStoryText(raw: unknown, label: string): string {
  if (typeof raw !== "string") {
    throw failure("invalid-argument", "SCENARIO_INVALID", `The ${label} is a string`);
  }
  const text = raw.normalize("NFC").trim();
  if ([...text].length > INTRO_MAX_LENGTH) {
    throw failure("invalid-argument", "SCENARIO_INVALID", `The ${label} has ${INTRO_MAX_LENGTH} characters at most`);
  }
  return text;
}

export const CHARACTER_NAME_MAX_LENGTH = 30;

/**
 * The character of a scenario: who speaks to the players of its games, in the chat and in the
 * hints, in place of the game master. A name and one of the avatars of the app.
 */
export interface ScenarioCharacter {
  name: string;
  avatarId: number;
}

/**
 * The character of a scenario as sent by the app: none (null), or a name of 1 to 30 characters,
 * trimmed, inner spaces collapsed, without control characters, and an avatar of the app.
 */
export function validateCharacter(raw: unknown): ScenarioCharacter | null {
  if (raw === null) return null;
  if (typeof raw !== "object" || Array.isArray(raw)) {
    throw failure("invalid-argument", "SCENARIO_INVALID", "The character is an object");
  }
  const { name: rawName, avatarId } = raw as { name?: unknown; avatarId?: unknown };
  if (typeof rawName !== "string") {
    throw failure("invalid-argument", "SCENARIO_INVALID", "The name of the character is a string");
  }
  const name = rawName.normalize("NFC").trim().replace(/\s+/gu, " ");
  const length = [...name].length;
  if (length < 1 || length > CHARACTER_NAME_MAX_LENGTH || /\p{Cc}/u.test(name)) {
    throw failure("invalid-argument", "SCENARIO_INVALID", `The name of the character has 1 to ${CHARACTER_NAME_MAX_LENGTH} characters`);
  }
  if (typeof avatarId !== "number" || !Number.isInteger(avatarId) || avatarId < 1 || avatarId > AVATAR_COUNT) {
    throw failure("invalid-argument", "SCENARIO_INVALID", `The avatar of the character is 1 to ${AVATAR_COUNT}`);
  }
  return { name, avatarId };
}

/** What the scenarios of a user depend on: whether they are premium, and how many they keep. */
export interface Keeping {
  premium: boolean;
  kept: number;
}

/** The scenarios [uid] keeps at most. */
export function scenarioLimitOf(keeping: Keeping): number {
  return keeping.premium ? PREMIUM_SCENARIOS_PER_USER : FREE_SCENARIOS_PER_USER;
}

/** Whether [uid] is premium and how many scenarios they keep at [nowMs], read in [transaction]. */
export async function readKeeping(transaction: Transaction, uid: string, nowMs: number): Promise<Keeping> {
  const [premium, kept] = await Promise.all([
    readPremium(uid, nowMs, transaction),
    transaction.get(db().collection(SCENARIOS).where("ownerId", "==", uid).where("expiresAt", ">", Timestamp.fromMillis(nowMs)).count()),
  ]);
  return { premium, kept: kept.data().count };
}

/**
 * When a scenario changed at [nowMs] expires, [current] its expiry until then (none for a new one):
 * kept while its owner is premium, or 48 hours later. A free user who keeps more than the free limit,
 * their premium over, no longer pushes it back: they keep their scenarios until they expire, without
 * keeping more than the free limit for good.
 */
export function expiresAtFrom(nowMs: number, keeping: Keeping, current: Timestamp | undefined): Timestamp {
  if (keeping.premium) return KEPT_WHILE_PREMIUM;
  const later = Timestamp.fromMillis(nowMs + SCENARIO_LIFETIME_MS);
  if (keeping.kept <= FREE_SCENARIOS_PER_USER || current === undefined || current.isEqual(KEPT_WHILE_PREMIUM)) return later;
  return current;
}

/**
 * The expiry of a scenario of [uid] changed at [nowMs], read in [transaction] before any write: see
 * [expiresAtFrom].
 */
export async function nextExpiresAt(transaction: Transaction, uid: string, nowMs: number, scenario: DocumentData): Promise<Timestamp> {
  return expiresAtFrom(nowMs, await readKeeping(transaction, uid, nowMs), scenario.expiresAt as Timestamp | undefined);
}

/** Whether a scenario is past its time: the TTL deletes it late, so the code decides. */
export function isExpired(scenario: DocumentData, nowMs: number): boolean {
  const expiresAt = scenario.expiresAt as Timestamp | undefined;
  return !expiresAt || expiresAt.toMillis() <= nowMs;
}

/**
 * The scenario of [uid], read in [transaction]: one that does not exist, is another user's or has
 * expired reads the same, as no scenario at all.
 */
export async function readOwnedScenario(
  transaction: Transaction,
  scenarioId: string,
  uid: string,
  nowMs: number,
): Promise<DocumentData> {
  const snapshot = await transaction.get(scenarioOf(scenarioId));
  const data = snapshot.data();
  if (!data || data.ownerId !== uid || isExpired(data, nowMs)) {
    throw failure("not-found", "SCENARIO_NOT_FOUND", "No scenario of this user has this id");
  }
  return data;
}

/**
 * The sounds of the app a scenario chooses for the intro of its games, played on the phones of the
 * players at the start. None by default.
 */
export const INTRO_SOUNDS = ["GONG", "SUSPENSE", "BELLS"];

/**
 * A sound of the intro chosen among [known], as sent by the app: none (null), or one of them. One the scenario
 * already holds ([current]) stays, even unknown to this server: an app of a newer version may have
 * chosen it, and an older one sends it back as it read it.
 */
export function validateSound(raw: unknown, known: string[], current: unknown): string | null {
  if (raw === null) return null;
  if (typeof raw === "string" && (known.includes(raw) || raw === current)) return raw;
  throw failure("invalid-argument", "SCENARIO_INVALID", "Unknown sound");
}

/** The missions of a scenario, in their order. */
export function missionsOf(scenario: DocumentData): ScenarioMission[] {
  return (scenario.missions as ScenarioMission[] | undefined) ?? [];
}
