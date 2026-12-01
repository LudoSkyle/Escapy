import { DocumentData, DocumentReference, Timestamp, Transaction } from "firebase-admin/firestore";
import { failure } from "../core/errors";
import { db } from "../core/firestore";
import { HintTrigger } from "../game/hintTrigger";

/**
 * scenarios/{scenarioId}: a game prepared ahead, read by its owner only. One document, missions and
 * answers included: the TTL of Firestore deletes a document alone, never its subcollections.
 */
export const SCENARIOS = "scenarios";

/** How long a scenario is kept after its last change: prepared one day, played the next. */
export const SCENARIO_LIFETIME_MS = 48 * 60 * 60 * 1000;

/** The scenarios a user keeps at once, the expired ones apart. */
export const SCENARIOS_PER_USER = 10;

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
  if (typeof raw !== "string") {
    throw failure("invalid-argument", "SCENARIO_INVALID", "The intro is a string");
  }
  const intro = raw.normalize("NFC").trim();
  if ([...intro].length > INTRO_MAX_LENGTH) {
    throw failure("invalid-argument", "SCENARIO_INVALID", `The intro has ${INTRO_MAX_LENGTH} characters at most`);
  }
  return intro;
}

/** When a scenario changed at [nowMs] expires: every change pushes it back. */
export function expiresAtFrom(nowMs: number): Timestamp {
  return Timestamp.fromMillis(nowMs + SCENARIO_LIFETIME_MS);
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
 * The sounds of the app a scenario chooses for its games, played on the phones of the players: an
 * ambience in a loop while the game runs, and a sound with the intro at the start. None by default.
 */
export const AMBIENCES = ["MYSTERY", "TENSION", "CLOCKWORK"];
export const INTRO_SOUNDS = ["GONG", "SUSPENSE", "BELLS"];

/**
 * A sound chosen among [known], as sent by the app: none (null), or one of them. One the scenario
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
