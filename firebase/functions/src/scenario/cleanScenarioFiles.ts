import { onDocumentDeleted } from "firebase-functions/v2/firestore";
import { bucket } from "../core/storage";
import { scenarioFilesPrefix } from "./scenario";

/**
 * Deletes the images of a scenario once it is gone, however it went: deleted by its owner, with
 * their account, or by the TTL of Firestore, which deletes the document alone. The games made from it
 * keep their copies.
 */
export const cleanScenarioFiles = onDocumentDeleted("scenarios/{scenarioId}", async (event) => {
  await bucket().deleteFiles({ prefix: scenarioFilesPrefix(event.params.scenarioId) });
});
