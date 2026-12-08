import { deleteApp, FirebaseApp, initializeApp } from "firebase/app";
import { Auth, connectAuthEmulator, getAuth } from "firebase/auth";
import { connectFunctionsEmulator, getFunctions, httpsCallable } from "firebase/functions";
import { getApps as getAdminApps, initializeApp as initializeAdminApp } from "firebase-admin/app";
import { getFirestore as getAdminFirestore, Timestamp } from "firebase-admin/firestore";
import { getStorage as getAdminStorage } from "firebase-admin/storage";
import { connectStorageEmulator, FirebaseStorage, getStorage } from "firebase/storage";
import { ACCOUNT_ACTIONS, GAME_ACTIONS, SCENARIO_ACTIONS } from "../../src/themes";

/** The demo project of the emulators: it needs no credentials and can never reach the real one. */
export const PROJECT_ID = "demo-escapy";
export const REGION = "europe-west1";
/** The default bucket of the demo project, the one the functions use on the emulators. */
export const BUCKET = `${PROJECT_ID}.appspot.com`;

/**
 * The port of an emulator, from the host emulators:exec gives the tests, or the port of
 * firebase.json: the tests may run on emulators of their own, beside those the app uses.
 */
function portOf(variable: string, fallback: number): number {
  const host = process.env[variable];
  return host ? Number(host.split(":").pop()) : fallback;
}

export const AUTH_PORT = portOf("FIREBASE_AUTH_EMULATOR_HOST", 9099);
export const FIRESTORE_PORT = portOf("FIRESTORE_EMULATOR_HOST", 8080);
export const STORAGE_PORT = portOf("FIREBASE_STORAGE_EMULATOR_HOST", 9199);
export const FUNCTIONS_PORT = Number(process.env.ESCAPY_FUNCTIONS_EMULATOR_PORT ?? 5001);

/** The callable that runs each action, as the app calls it. */
const THEMES: [string, Record<string, unknown>][] = [["account", ACCOUNT_ACTIONS], ["game", GAME_ACTIONS], ["scenario", SCENARIO_ACTIONS]];

/** The callable of the theme of an action, and what it receives: `{ action, data }`. */
export function themedCall(name: string, data?: unknown): { callable: string; data: unknown } {
  const theme = THEMES.find(([, actions]) => Object.prototype.hasOwnProperty.call(actions, name));
  if (!theme) throw new Error(`No callable runs the action ${name}`);
  return { callable: theme[0], data: { action: name, data } };
}

/** A client of the emulators, as the app is: its own Auth session, its own calls. */
export interface TestClient {
  app: FirebaseApp;
  auth: Auth;
  storage: FirebaseStorage;
  /** Calls an action, by its name, through the callable of its theme. */
  call<T = unknown>(name: string, data?: unknown): Promise<T>;
  /** Calls a callable as it is, by its name. */
  callRaw<T = unknown>(callable: string, data?: unknown): Promise<T>;
  close(): Promise<void>;
}

let clientCount = 0;

export function newClient(): TestClient {
  const app = initializeApp({ projectId: PROJECT_ID, apiKey: "demo-api-key", storageBucket: BUCKET }, `client-${clientCount++}`);
  const auth = getAuth(app);
  connectAuthEmulator(auth, `http://127.0.0.1:${AUTH_PORT}`, { disableWarnings: true });
  const functions = getFunctions(app, REGION);
  connectFunctionsEmulator(functions, "127.0.0.1", FUNCTIONS_PORT);
  const storage = getStorage(app);
  connectStorageEmulator(storage, "127.0.0.1", STORAGE_PORT);
  return {
    app,
    auth,
    storage,
    async call<T>(name: string, data?: unknown): Promise<T> {
      const themed = themedCall(name, data);
      const result = await httpsCallable(functions, themed.callable)(themed.data);
      return result.data as T;
    },
    async callRaw<T>(callable: string, data?: unknown): Promise<T> {
      const result = await httpsCallable(functions, callable)(data);
      return result.data as T;
    },
    close: () => deleteApp(app),
  };
}

/** The Admin SDK on the emulators (their hosts are set by emulators:exec), to check what was written. */
export function adminFirestore() {
  initializeAdmin();
  return getAdminFirestore();
}

/** The bucket of the emulators, through the Admin SDK, to check what was stored. */
export function adminBucket() {
  initializeAdmin();
  return getAdminStorage().bucket(BUCKET);
}

function initializeAdmin() {
  if (getAdminApps().length === 0) {
    initializeAdminApp({ projectId: PROJECT_ID, storageBucket: BUCKET });
  }
}

/** Deletes every document and every account of the emulators, between two tests. */
export async function clearEmulators(): Promise<void> {
  await fetch(`http://127.0.0.1:${FIRESTORE_PORT}/emulator/v1/projects/${PROJECT_ID}/databases/(default)/documents`, { method: "DELETE" });
  await fetch(`http://127.0.0.1:${AUTH_PORT}/emulator/v1/projects/${PROJECT_ID}/accounts`, { method: "DELETE" });
}

/** The reason a call was refused with, from the details the function sent. */
export async function failureOf(call: Promise<unknown>): Promise<{ code: string; reason: string | undefined }> {
  try {
    await call;
  } catch (error) {
    const functionsError = error as { code?: string; details?: { reason?: string } };
    return { code: functionsError.code ?? "", reason: functionsError.details?.reason };
  }
  throw new Error("The call succeeded");
}

/** Makes [uid] premium for a day: a game master who runs several games at once (ADR-0007). */
export async function makePremium(uid: string): Promise<void> {
  await adminFirestore()
    .collection("users")
    .doc(uid)
    .update({ premium: { until: Timestamp.fromMillis(Date.now() + 24 * 60 * 60 * 1000) } });
}
