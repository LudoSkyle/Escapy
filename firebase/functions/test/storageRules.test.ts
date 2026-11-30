import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
  RulesTestEnvironment,
} from "@firebase/rules-unit-testing";
import { doc, setDoc, Timestamp } from "firebase/firestore";
import { deleteObject, getBytes, listAll, ref, uploadBytes, uploadString } from "firebase/storage";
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

// alice runs the game, bob plays in it, carol does not; "reserved" may be sent, "sent" was sent,
// "waiting" was prepared in a scenario and is not sent yet. alice owns the scenarios: "attic" is kept,
// "old" expired
beforeEach(async () => {
  await testEnv.clearFirestore();
  await testEnv.clearStorage();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const firestore = context.firestore();
    await setDoc(doc(firestore, "games/manor"), {
      masterId: "alice",
      memberIds: ["alice", "bob"],
      status: "RUNNING",
      pendingHintImages: ["reserved"],
    });
    await setDoc(doc(firestore, "games/manor/hints/sent"), { type: "IMAGE", text: "" });
    await uploadBytes(ref(context.storage(), "games/manor/hints/sent.jpg"), image, JPEG);
    await uploadBytes(ref(context.storage(), "games/manor/hints/waiting.jpg"), image, JPEG);
    const later = Timestamp.fromMillis(Date.now() + 60 * 60 * 1000);
    const earlier = Timestamp.fromMillis(Date.now() - 1000);
    await setDoc(doc(firestore, "scenarios/attic"), { ownerId: "alice", expiresAt: later, pendingHintImages: ["reserved"] });
    await setDoc(doc(firestore, "scenarios/old"), { ownerId: "alice", expiresAt: earlier, pendingHintImages: ["reserved"] });
    await uploadBytes(ref(context.storage(), "scenarios/attic/hints/kept.jpg"), image, JPEG);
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

  test("the members read the image of a hint sent, the game master every image, and nobody lists them", async () => {
    const alice = testEnv.authenticatedContext("alice").storage();
    const bob = testEnv.authenticatedContext("bob").storage();
    await assertSucceeds(getBytes(ref(bob, "games/manor/hints/sent.jpg")));
    await assertFails(getBytes(ref(bob, "games/manor/hints/waiting.jpg")));
    await assertSucceeds(getBytes(ref(alice, "games/manor/hints/sent.jpg")));
    await assertSucceeds(getBytes(ref(alice, "games/manor/hints/waiting.jpg")));
    await assertFails(listAll(ref(bob, "games/manor/hints")));
    await assertFails(listAll(ref(alice, "games/manor/hints")));
    await assertFails(getBytes(ref(testEnv.authenticatedContext("carol").storage(), "games/manor/hints/sent.jpg")));
    await assertFails(getBytes(ref(testEnv.unauthenticatedContext().storage(), "games/manor/hints/sent.jpg")));
  });
});

describe("the images of the hints of a scenario", () => {
  test("its owner sends the image of a reserved hint once while the scenario is kept, and reads it", async () => {
    const alice = testEnv.authenticatedContext("alice").storage();
    await assertSucceeds(uploadBytes(ref(alice, "scenarios/attic/hints/reserved.jpg"), image, JPEG));
    await assertFails(uploadBytes(ref(alice, "scenarios/attic/hints/reserved.jpg"), image, JPEG));
    await assertFails(uploadBytes(ref(alice, "scenarios/attic/hints/other.jpg"), image, JPEG));
    await assertFails(uploadBytes(ref(alice, "scenarios/old/hints/reserved.jpg"), image, JPEG));
    await assertSucceeds(getBytes(ref(alice, "scenarios/attic/hints/kept.jpg")));
    await assertFails(listAll(ref(alice, "scenarios/attic/hints")));
    await assertFails(deleteObject(ref(alice, "scenarios/attic/hints/kept.jpg")));
  });

  test("nobody else sends nor reads one", async () => {
    const bob = testEnv.authenticatedContext("bob").storage();
    await assertFails(uploadBytes(ref(bob, "scenarios/attic/hints/reserved.jpg"), image, JPEG));
    await assertFails(getBytes(ref(bob, "scenarios/attic/hints/kept.jpg")));
    await assertFails(getBytes(ref(testEnv.unauthenticatedContext().storage(), "scenarios/attic/hints/kept.jpg")));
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
