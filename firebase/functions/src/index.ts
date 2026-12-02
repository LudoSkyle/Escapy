import { initializeApp } from "firebase-admin/app";
import { setGlobalOptions } from "firebase-functions/v2";

initializeApp();

// Next to the Firestore database: a function and its data in the same region
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });

export { deleteAccount } from "./account/deleteAccount";
export { addTime } from "./game/addTime";
export { cancelGame } from "./game/cancelGame";
export { cancelHintTrigger } from "./game/cancelHintTrigger";
export { createGame } from "./game/createGame";
export { deleteHint } from "./game/deleteHint";
export { deleteMission } from "./game/deleteMission";
export { deleteStaleGames } from "./game/deleteStaleGames";
export { detectChatKeywords } from "./game/detectChatKeywords";
export { endGame } from "./game/endGame";
export { expireGame } from "./game/expireGame";
export { getServerTime } from "./game/getServerTime";
export { joinGame } from "./game/joinGame";
export { kickPlayer } from "./game/kickPlayer";
export { leaveGame } from "./game/leaveGame";
export { pauseGame } from "./game/pauseGame";
export { reserveHintImage } from "./game/reserveHintImage";
export { resumeGame } from "./game/resumeGame";
export { saveMission } from "./game/saveMission";
export { sendDueHints } from "./game/sendDueHints";
export { sendHint } from "./game/sendHint";
export { sendPreparedHint } from "./game/sendPreparedHint";
export { sendTriggeredHints } from "./game/sendTriggeredHints";
export { startGame } from "./game/startGame";
export { scanQrCode } from "./game/scanQrCode";
export { submitAnswer } from "./game/submitAnswer";
export { unlockMission } from "./game/unlockMission";
export { validateMission } from "./game/validateMission";
export { ensureProfile } from "./profile/ensureProfile";
export { updateProfile } from "./profile/updateProfile";
export { completeScenarioImport } from "./scenario/completeScenarioImport";
export { deleteScenario } from "./scenario/deleteScenario";
export { deleteScenarioMission } from "./scenario/deleteScenarioMission";
export { importScenario } from "./scenario/importScenario";
export { saveScenario } from "./scenario/saveScenario";
export { saveScenarioMission } from "./scenario/saveScenarioMission";
export { cleanScenarioFiles } from "./scenario/cleanScenarioFiles";
export { deleteScenarioHint } from "./scenario/deleteScenarioHint";
export { reserveScenarioHintImage } from "./scenario/reserveScenarioHintImage";
export { saveScenarioHint } from "./scenario/saveScenarioHint";
export { saveScenarioHintSettings } from "./scenario/saveScenarioHintSettings";
