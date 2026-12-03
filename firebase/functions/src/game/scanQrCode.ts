import { onCall } from "firebase-functions/v2/https";
import { requestData, requireUid } from "../core/auth";
import { failure } from "../core/errors";
import { PLAYERS } from "../core/firestore";
import { TriggeringEvent } from "./hintTrigger";
import { Journal } from "./journal";
import { qrTokenOf } from "./mission";
import { readMissions, solve, unlock } from "./missionData";
import { onGame, playedMsAt, requireStarted } from "./timer";

/** What a QR code scanned did: a mission solved or unlocked, now or already before. */
export type ScanResult = "SOLVED" | "UNLOCKED" | "ALREADY_SOLVED" | "ALREADY_UNLOCKED";

/** What the scan did, and to which mission: its title, which the players see from now on. */
export interface ScanQrCodeResponse {
  result: ScanResult;
  missionId: string;
  missionTitle: string;
}

/**
 * A QR code of a mission, scanned by a member of a running game: it solves the active QR code mission
 * whose code it holds, or unlocks the locked mission it triggers. A code of a mission still locked,
 * of another game, or no code of a mission at all reads the same: nothing in this game, for now. A
 * code scanned again does nothing more. Codes are 80 random bits: a scan needs no counting of tries.
 */
export const scanQrCode = onCall(async (request): Promise<ScanQrCodeResponse> => {
  const uid = requireUid(request);
  const data = requestData(request);
  const token = qrTokenOf(data.code);
  if (token === null) {
    throw failure("not-found", "QR_CODE_UNKNOWN", "This is no QR code of a mission");
  }

  // A mission solved may send the hints it triggers, after the scan is recorded
  const triggering = new TriggeringEvent();
  const outcome = await onGame(uid, data.gameId, false, async ({ transaction, game, data: current, nowMs }) => {
    if (current.status === "FINISHED") return "FINISHED" as const;
    requireStarted(current);
    if (current.status === "PAUSED") {
      throw failure("failed-precondition", "GAME_PAUSED", "The game is paused: scans wait for it to go on");
    }
    // Reads first: the player's name, then the missions
    const player = current.masterId === uid ? null : await transaction.get(game.collection(PLAYERS).doc(uid));
    const missions = await readMissions(transaction, game);
    const username = player === null
      ? (current.master as { username: string }).username
      : (player.data()?.username as string | undefined) ?? "";
    const user = { userId: uid, username };
    const journal = new Journal(transaction, game, nowMs);

    const toUnlock = missions.find((mission) => mission.data.trigger?.type === "QR_SCAN" && mission.data.unlockQrToken === token);
    if (toUnlock && toUnlock.data.state === "LOCKED") {
      unlock(transaction, game, toUnlock, journal, { cause: "QR_SCAN", user }, playedMsAt(current, nowMs));
      return { result: "UNLOCKED" as const, missionId: toUnlock.id, missionTitle: toUnlock.data.title as string };
    }
    // A locked mission does not exist for the players: its code reads as no code
    const toSolve = missions.find((mission) => mission.data.type === "QR" && mission.data.solveQrToken === token && mission.data.state !== "LOCKED");
    if (toSolve) {
      if (toSolve.data.state === "SOLVED") return { result: "ALREADY_SOLVED" as const, missionId: toSolve.id, missionTitle: toSolve.data.title as string };
      journal.add({ type: "QR_SCANNED", missionId: toSolve.id, missionTitle: toSolve.data.title, user });
      solve(transaction, game, current, missions, toSolve, user, nowMs, journal);
      triggering.record(game, current);
      return { result: "SOLVED" as const, missionId: toSolve.id, missionTitle: toSolve.data.title as string };
    }
    if (toUnlock) return { result: "ALREADY_UNLOCKED" as const, missionId: toUnlock.id, missionTitle: toUnlock.data.title as string };
    throw failure("not-found", "QR_CODE_UNKNOWN", "No mission of this game, for now, has this QR code");
  });

  await triggering.sendHints();
  if (outcome === "FINISHED") {
    throw failure("failed-precondition", "GAME_FINISHED", "The game is over");
  }
  return outcome;
});
