import { DocumentReference, Timestamp, Transaction } from "firebase-admin/firestore";

/** The journal of a game, read by its game master only: what the players tried, what unlocked. */
export const EVENTS = "events";

/** Who did something in the journal: a player, or the game master. */
export interface JournalUser {
  userId: string;
  username: string;
}

/** Why a mission unlocked: its trigger, or the game master by hand. */
export type UnlockCause =
  | { cause: "ON_START" }
  | { cause: "AFTER_MISSION"; afterMissionTitle: string }
  | { cause: "MANUAL" }
  | { cause: "CHAT_KEYWORD"; user: JournalUser; keyword: string }
  | { cause: "QR_SCAN"; user: JournalUser };

/** An entry of the journal, about a mission: an answer sent, a mission unlocked, validated or closed. */
export type JournalEntry =
  | { type: "ANSWER"; missionId: string; missionTitle: string; user: JournalUser; answer: string; correct: boolean }
  | ({ type: "MISSION_UNLOCKED"; missionId: string; missionTitle: string } & UnlockCause)
  | { type: "MISSION_VALIDATED"; missionId: string; missionTitle: string; user: JournalUser }
  | { type: "MISSION_CLOSED"; missionId: string; missionTitle: string }
  | { type: "QR_SCANNED"; missionId: string; missionTitle: string; user: JournalUser };

/**
 * The entries a transaction adds to the journal of a game, all at its server time: each one a
 * microsecond after the one before (Firestore keeps no finer time), so that they read in the order
 * they happened (an answer, then the missions it unlocked).
 */
export class Journal {
  private count = 0;

  constructor(
    private readonly transaction: Transaction,
    private readonly game: DocumentReference,
    private readonly nowMs: number,
  ) {}

  add(entry: JournalEntry): void {
    const seconds = Math.floor(this.nowMs / 1000);
    const nanoseconds = (this.nowMs - seconds * 1000) * 1_000_000 + this.count * 1000;
    this.count += 1;
    this.transaction.create(this.game.collection(EVENTS).doc(), { ...entry, at: new Timestamp(seconds, nanoseconds) });
  }
}
