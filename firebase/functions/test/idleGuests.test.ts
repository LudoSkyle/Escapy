import { createUserWithEmailAndPassword, signInAnonymously } from "firebase/auth";
import { getAuth, UserRecord } from "firebase-admin/auth";
import { afterEach, beforeAll, beforeEach, describe, expect, test } from "vitest";
import { deleteGuestsIdleSince, isIdleGuest } from "../src/account/deleteIdleGuests";
import { adminFirestore, clearEmulators, newClient, TestClient } from "./support/emulators";
import { failRevenueCat, resetRevenueCat } from "./support/revenueCat";

const HOUR_MS = 60 * 60 * 1000;

/** An account as Firebase Auth reads it: only what the sweep looks at. */
function account(providers: number, lastRefreshTime: string | undefined): UserRecord {
  return {
    providerData: Array.from({ length: providers }, () => ({ providerId: "password" })),
    metadata: { creationTime: "2026-01-01T00:00:00Z", lastSignInTime: "2026-01-01T00:00:00Z", lastRefreshTime },
  } as unknown as UserRecord;
}

describe("an idle guest", () => {
  const before = Date.UTC(2026, 10, 7);

  test("is a guest whose last use is before the limit", () => {
    expect(isIdleGuest(account(0, "2026-11-01T00:00:00Z"), before)).toBe(true);
  });

  test("is not a guest who used the app since", () => {
    expect(isIdleGuest(account(0, "2026-12-01T00:00:00Z"), before)).toBe(false);
  });

  test("is never a member, whatever their last use", () => {
    expect(isIdleGuest(account(1, "2026-01-01T00:00:00Z"), before)).toBe(false);
  });

  test("falls back on the last sign-in when the token was never refreshed", () => {
    expect(isIdleGuest(account(0, undefined), before)).toBe(true);
  });
});

describe("deleteGuestsIdleSince", () => {
  let clients: TestClient[] = [];

  beforeAll(() => {
    // The code runs here, on the Admin SDK of the tests: RevenueCat is the stub of the emulators
    process.env.REVENUECAT_API_URL = "http://127.0.0.1:9996";
    process.env.REVENUECAT_SECRET_KEY = "test-revenuecat-secret";
  });

  beforeEach(async () => {
    await clearEmulators();
    await resetRevenueCat();
    clients = [];
    adminFirestore();
  });

  afterEach(async () => {
    await Promise.all(clients.map((client) => client.close()));
  });

  test("deletes the idle guests with their data and leaves the members", async () => {
    // Given
    const guestClient = newClient();
    const memberClient = newClient();
    clients.push(guestClient, memberClient);
    const { user: guest } = await signInAnonymously(guestClient.auth);
    await guestClient.call("ensureProfile");
    await guestClient.call("createGame", { title: "Le manoir", durationMinutes: 60 });
    const { user: member } = await createUserWithEmailAndPassword(memberClient.auth, "member@example.com", "Escapy-2026!");
    await memberClient.call("ensureProfile");

    // When: everyone counts as idle an hour from now
    const deleted = await deleteGuestsIdleSince(Date.now() + HOUR_MS);

    // Then
    expect(deleted).toBe(1);
    await expect(getAuth().getUser(guest.uid)).rejects.toMatchObject({ code: "auth/user-not-found" });
    expect((await adminFirestore().collection("users").doc(guest.uid).get()).exists).toBe(false);
    expect((await adminFirestore().collection("games").where("masterId", "==", guest.uid).get()).size).toBe(0);
    expect((await getAuth().getUser(member.uid)).uid).toBe(member.uid);
    expect((await adminFirestore().collection("users").doc(member.uid).get()).exists).toBe(true);
  });

  test("leaves a guest who used the app since the limit", async () => {
    // Given
    const guestClient = newClient();
    clients.push(guestClient);
    const { user: guest } = await signInAnonymously(guestClient.auth);
    await guestClient.call("ensureProfile");

    // When
    const deleted = await deleteGuestsIdleSince(Date.now() - HOUR_MS);

    // Then
    expect(deleted).toBe(0);
    expect((await adminFirestore().collection("users").doc(guest.uid).get()).exists).toBe(true);
  });

  test("goes on with the other guests when one deletion fails", async () => {
    // Given
    const first = newClient();
    const second = newClient();
    clients.push(first, second);
    await signInAnonymously(first.auth);
    await first.call("ensureProfile");
    await signInAnonymously(second.auth);
    await second.call("ensureProfile");
    await failRevenueCat(1);

    // When
    const deleted = await deleteGuestsIdleSince(Date.now() + HOUR_MS);
    const left = await deleteGuestsIdleSince(Date.now() + HOUR_MS);

    // Then
    expect(deleted).toBe(1);
    expect(left).toBe(1);
  });
});
