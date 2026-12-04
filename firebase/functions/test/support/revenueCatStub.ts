import { createServer, IncomingMessage, Server } from "node:http";

/**
 * A stub of the RevenueCat API, for the functions on the emulators (`.env.demo-escapy` points them
 * at it): it keeps the customers the tests give it, and the calls it received. Started once for every
 * file by vitest (globalSetup); the tests drive it over HTTP, from their own process.
 */
export const REVENUECAT_STUB_PORT = 9996;
export const REVENUECAT_STUB_URL = `http://127.0.0.1:${REVENUECAT_STUB_PORT}`;
/** The secret key of `.secret.local`. */
const AUTHORIZATION = "Bearer test-revenuecat-secret";

const subscribers = new Map<string, unknown>();
let calls: string[] = [];
let failures = 0;

async function bodyOf(request: IncomingMessage): Promise<unknown> {
  const chunks: Buffer[] = [];
  for await (const chunk of request) chunks.push(chunk as Buffer);
  return chunks.length === 0 ? null : JSON.parse(Buffer.concat(chunks).toString("utf8"));
}

function serve(): Server {
  return createServer(async (request, response) => {
    const url = new URL(request.url ?? "/", REVENUECAT_STUB_URL);
    const send = (status: number, body: unknown) => {
      response.writeHead(status, { "Content-Type": "application/json" });
      response.end(JSON.stringify(body));
    };
    // What the tests do
    if (url.pathname === "/test/reset") {
      subscribers.clear();
      calls = [];
      failures = 0;
      return send(200, {});
    }
    if (url.pathname === "/test/calls") return send(200, calls);
    if (url.pathname === "/test/fail") {
      failures = Number(url.searchParams.get("count") ?? 1);
      return send(200, {});
    }
    const testSubscriber = url.pathname.match(/^\/test\/subscribers\/(.+)$/);
    if (testSubscriber) {
      subscribers.set(decodeURIComponent(testSubscriber[1]), await bodyOf(request));
      return send(200, {});
    }
    // What the functions do
    const subscriber = url.pathname.match(/^\/v1\/subscribers\/(.+)$/);
    if (!subscriber) return send(404, {});
    if (request.headers.authorization !== AUTHORIZATION) return send(401, {});
    const id = decodeURIComponent(subscriber[1]);
    calls.push(`${request.method} ${id}`);
    if (failures > 0) {
      failures--;
      return send(500, {});
    }
    if (request.method === "DELETE") {
      const existed = subscribers.delete(id);
      return send(existed ? 200 : 404, {});
    }
    return send(200, { subscriber: subscribers.get(id) ?? { subscriptions: {}, non_subscriptions: {} } });
  });
}

/** Starts the stub before every file, and stops it after them (vitest globalSetup). */
export default async function setup(): Promise<() => Promise<void>> {
  const server = serve();
  await new Promise<void>((resolve) => server.listen(REVENUECAT_STUB_PORT, "127.0.0.1", resolve));
  return () => new Promise<void>((resolve) => server.close(() => resolve()));
}
