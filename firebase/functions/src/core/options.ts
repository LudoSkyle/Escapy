import { setGlobalOptions } from "firebase-functions/v2";

/**
 * The options of every function, set before any of them is made: imported first by `index.ts`. A
 * function made before them would run in the default region (us-central1), and a deploy would take
 * it for a new function, the one of europe-west1 for a deleted one.
 */
// Next to the Firestore database: a function and its data in the same region
export const REGION = "europe-west1";

setGlobalOptions({ region: REGION, maxInstances: 10 });
