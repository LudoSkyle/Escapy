import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
  RulesTestEnvironment,
} from "@firebase/rules-unit-testing";
import { doc, setDoc } from "firebase/firestore";
import { deleteObject, getBytes, ref, uploadBytes, uploadString } from "firebase/storage";
import { afterAll, beforeAll, beforeEach, describe, test } from "vitest";
import { FIRESTORE_PORT, PROJECT_ID, STORAGE_PORT } from "./support/emulators";

let testEnv: RulesTestEnvironment;

const JPEG = { contentType: "image/jpeg" };
const image = new Uint8Array([0xff, 0xd8, 0xff, 0xd9]);

beforeAll(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    storage: {
      rules: readFileSync(resolve(__dirname, "../../storage.rules"), "utf8"),
      host: "127.0.0.1",
      port: STORAGE_PORT,
    },
    firestore: {
      rules: readFileSync(resolve(__dirname, "../../firestore.rules"), "utf8"),
      host: "127.0.0.1",
      port: FIRESTORE_PORT,
    },
  });
});

afterAll(async () => {
  await testEnv.cleanup();
});

// alice runs the game, bob plays in it, carol does not; "reserved" may be sent, "sent" was sent
beforeEach(async () => {
  await testEnv.clearFirestore();
  await testEnv.clearStorage();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const firestore = context.firestore();
    await setDoc(doc(firestore, "games/manor"), { masterId: "alice", memberIds: ["alice", "bob"], status: "RUNNING" });
    await setDoc(doc(firestore, "games/manor/hintUploads/reserved"), { createdAt: 1 });
    await setDoc(doc(firestore, "games/manor/hintUploads/sent"), { createdAt: 1 });
    await setDoc(doc(firestore, "games/manor/hints/sent"), { type: "IMAGE", text: "" });
    await uploadBytes(ref(context.storage(), "games/manor/hints/sent.jpg"), image, JPEG);
  });
});

describe("the images of the hints", () => {
  test("the game master sends the image of a reserved hint, once, as a JPEG of 3 MB at most", async () => {
    const alice = testEnv.authenticatedContext("alice").storage();
    await assertSucceeds(uploadBytes(ref(alice, "games/manor/hints/reserved.jpg"), image, JPEG));
    await assertFails(uploadBytes(ref(alice, "games/manor/hints/reserved.jpg"), image, JPEG));
    await assertFails(uploadBytes(ref(alice, "games/manor/hints/other.jpg"), image, JPEG));
    await assertFails(uploadBytes(ref(alice, "games/manor/hints/sent.jpg"), image, JPEG));
    await assertFails(uploadString(ref(alice, "games/manor/hints/reserved.png"), "data", "raw", { contentType: "image/png" }));
    await assertFails(uploadBytes(ref(alice, "games/manor/hints/reserved.jpg"), new Uint8Array(3 * 1024 * 1024 + 1), JPEG));
    await assertFails(deleteObject(ref(alice, "games/manor/hints/sent.jpg")));
  });

  test("a player neither sends nor deletes an image", async () => {
    const bob = testEnv.authenticatedContext("bob").storage();
    await assertFails(uploadBytes(ref(bob, "games/manor/hints/reserved.jpg"), image, JPEG));
    await assertFails(deleteObject(ref(bob, "games/manor/hints/sent.jpg")));
  });

  test("the members read the images, and nobody else", async () => {
    await assertSucceeds(getBytes(ref(testEnv.authenticatedContext("bob").storage(), "games/manor/hints/sent.jpg")));
    await assertSucceeds(getBytes(ref(testEnv.authenticatedContext("alice").storage(), "games/manor/hints/sent.jpg")));
    await assertFails(getBytes(ref(testEnv.authenticatedContext("carol").storage(), "games/manor/hints/sent.jpg")));
    await assertFails(getBytes(ref(testEnv.unauthenticatedContext().storage(), "games/manor/hints/sent.jpg")));
  });
});

describe("every other path", () => {
  test("refuses every read and every write, signed in or not", async () => {
    const alice = testEnv.authenticatedContext("alice").storage();
    const anonymous = testEnv.unauthenticatedContext().storage();
    await assertFails(uploadString(ref(alice, "games/manor/other/image.jpg"), "data"));
    await assertFails(getBytes(ref(alice, "users/alice/avatar.png")));
    await assertFails(uploadString(ref(anonymous, "any.txt"), "data"));
  });
});
