/** The stub of RevenueCat (`revenueCatStub.mjs`), where `.env.demo-escapy` sends the functions. */
const REVENUECAT_STUB_URL = "http://127.0.0.1:9996";

/** Forgets the customers and the calls of the stub of RevenueCat, between two tests. */
export async function resetRevenueCat(): Promise<void> {
  await fetch(`${REVENUECAT_STUB_URL}/test/reset`, { method: "POST" });
}

/** Gives the stub of RevenueCat the purchases of [uid], as `GET /v1/subscribers` gives them. */
export async function givePurchases(uid: string, subscriber: unknown): Promise<void> {
  await fetch(`${REVENUECAT_STUB_URL}/test/subscribers/${encodeURIComponent(uid)}`, { method: "POST", body: JSON.stringify(subscriber) });
}

/** The calls the functions made to RevenueCat, as `METHOD uid`. */
export async function revenueCatCalls(): Promise<string[]> {
  return (await fetch(`${REVENUECAT_STUB_URL}/test/calls`)).json() as Promise<string[]>;
}

/** Makes the next [count] calls of the functions to RevenueCat fail. */
export async function failRevenueCat(count: number): Promise<void> {
  await fetch(`${REVENUECAT_STUB_URL}/test/fail?count=${count}`, { method: "POST" });
}
