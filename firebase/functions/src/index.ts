// First: the options every function is made with
import "./core/options";
import { initializeApp } from "firebase-admin/app";
import { themed } from "./core/actions";
import { REVENUECAT_SECRET_KEY } from "./account/revenueCat";
import { ACCOUNT_ACTIONS, GAME_ACTIONS, SCENARIO_ACTIONS } from "./themes";

initializeApp();

// The callables, one per theme, each running the actions of its theme: a warm instance serves them
// all, rather than each action waiting for its own to start
// The account reads the purchases of the premium, and deletes them with the account
export const account = themed(ACCOUNT_ACTIONS, { secrets: [REVENUECAT_SECRET_KEY] });
export const game = themed(GAME_ACTIONS);
export const scenario = themed(SCENARIO_ACTIONS);

// What runs on its own: on a write, on a schedule
export { deleteIdleGuests } from "./account/deleteIdleGuests";
export { endPremiums } from "./account/endPremiums";
export { revenueCatWebhook } from "./account/revenueCatWebhook";
export { deleteStaleGames } from "./game/deleteStaleGames";
export { detectChatKeywords } from "./game/detectChatKeywords";
export { sendTriggeredHints } from "./game/sendTriggeredHints";
export { cleanScenarioFiles } from "./scenario/cleanScenarioFiles";
