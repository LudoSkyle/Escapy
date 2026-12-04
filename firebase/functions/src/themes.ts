import { Action } from "./core/actions";
import { deleteAccount } from "./account/deleteAccount";
import { refreshPremium } from "./account/refreshPremium";
import { addTime } from "./game/addTime";
import { cancelGame } from "./game/cancelGame";
import { cancelHintTrigger } from "./game/cancelHintTrigger";
import { createGame } from "./game/createGame";
import { deleteHint } from "./game/deleteHint";
import { deleteMission } from "./game/deleteMission";
import { endGame } from "./game/endGame";
import { expireGame } from "./game/expireGame";
import { getServerTime } from "./game/getServerTime";
import { joinGame } from "./game/joinGame";
import { kickPlayer } from "./game/kickPlayer";
import { leaveGame } from "./game/leaveGame";
import { pauseGame } from "./game/pauseGame";
import { reserveHintImage } from "./game/reserveHintImage";
import { resumeGame } from "./game/resumeGame";
import { saveMission } from "./game/saveMission";
import { scanQrCode } from "./game/scanQrCode";
import { sendDueHints } from "./game/sendDueHints";
import { sendHint } from "./game/sendHint";
import { sendPreparedHint } from "./game/sendPreparedHint";
import { startGame } from "./game/startGame";
import { submitAnswer } from "./game/submitAnswer";
import { unlockMission } from "./game/unlockMission";
import { validateMission } from "./game/validateMission";
import { ensureProfile } from "./profile/ensureProfile";
import { updateProfile } from "./profile/updateProfile";
import { completeScenarioImport } from "./scenario/completeScenarioImport";
import { deleteScenario } from "./scenario/deleteScenario";
import { deleteScenarioHint } from "./scenario/deleteScenarioHint";
import { deleteScenarioMission } from "./scenario/deleteScenarioMission";
import { importScenario } from "./scenario/importScenario";
import { reserveScenarioHintImage } from "./scenario/reserveScenarioHintImage";
import { saveScenario } from "./scenario/saveScenario";
import { saveScenarioHint } from "./scenario/saveScenarioHint";
import { saveScenarioHintSettings } from "./scenario/saveScenarioHintSettings";
import { saveScenarioMission } from "./scenario/saveScenarioMission";

// The actions of each callable of the backend, by name: one Cloud Function per theme (see
// docs/adr/0006-une-fonction-par-theme.md)

/** The account and the profile of the user who calls: `account`. */
export const ACCOUNT_ACTIONS: Record<string, Action> = {
  deleteAccount,
  ensureProfile,
  refreshPremium,
  updateProfile,
};

/** A game, from its creation to its end, its missions and its hints: `game`. What a game master
 * and their players call while they play goes to one function, which stays warm for all of them. */
export const GAME_ACTIONS: Record<string, Action> = {
  addTime,
  cancelGame,
  cancelHintTrigger,
  createGame,
  deleteHint,
  deleteMission,
  endGame,
  expireGame,
  getServerTime,
  joinGame,
  kickPlayer,
  leaveGame,
  pauseGame,
  reserveHintImage,
  resumeGame,
  saveMission,
  scanQrCode,
  sendDueHints,
  sendHint,
  sendPreparedHint,
  startGame,
  submitAnswer,
  unlockMission,
  validateMission,
};

/** The scenarios a game master prepares, and their import: `scenario`. */
export const SCENARIO_ACTIONS: Record<string, Action> = {
  completeScenarioImport,
  deleteScenario,
  deleteScenarioHint,
  deleteScenarioMission,
  importScenario,
  reserveScenarioHintImage,
  saveScenario,
  saveScenarioHint,
  saveScenarioHintSettings,
  saveScenarioMission,
};
