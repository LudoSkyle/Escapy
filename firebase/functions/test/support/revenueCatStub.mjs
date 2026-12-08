// A stub of the RevenueCat API, for the functions on the emulators (`.env.demo-escapy` points them at
// it): it keeps the customers it is given, and the calls it received. Plain JavaScript, so that Node
// runs it on its own: vitest starts it before the tests (globalSetup), `scripts/emulators.sh` beside
// the emulators of the app (`node test/support/revenueCatStub.mjs`). Both run on the same port: tests
// run aside from the app use the stub already there.
import { createServer } from "node:http";
import { pathToFileURL } from "node:url";

const PORT = 9996;
/** The secret key of `.secret.local`. */
const AUTHORIZATION = "Bearer test-revenuecat-secret";

const subscribers = new Map();
let calls = [];
let failures = 0;

async function bodyOf(request) {
  const chunks = [];
  for await (const chunk of request) chunks.push(chunk);
  return chunks.length === 0 ? null : JSON.parse(Buffer.concat(chunks).toString("utf8"));
}

function serve() {
  return createServer(async (request, response) => {
    const url = new URL(request.url ?? "/", `http://127.0.0.1:${PORT}`);
    const send = (status, body) => {
      response.writeHead(status, { "Content-Type": "application/json" });
      response.end(JSON.stringify(body));
    };
    // What the tests do, or a developer trying the app: `POST /test/subscribers/<uid>` with a customer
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
      return send(subscribers.delete(id) ? 200 : 404, {});
    }
    return send(200, { subscriber: subscribers.get(id) ?? { subscriptions: {}, non_subscriptions: {} } });
  });
}

/** Starts the stub, or keeps the one already running; resolves to what stops it. */
async function start() {
  const server = serve();
  try {
    await new Promise((resolve, reject) => {
      server.once("error", reject);
      server.listen(PORT, "127.0.0.1", resolve);
    });
  } catch (error) {
    if (error.code === "EADDRINUSE") return async () => {};
    throw error;
  }
  return () => new Promise((resolve) => server.close(() => resolve()));
}

/** vitest globalSetup: started before every file, stopped after them. */
export default start;

if (import.meta.url === pathToFileURL(process.argv[1] ?? "").href) {
  await start();
  console.log(`Stub of RevenueCat on http://127.0.0.1:${PORT}`);
}
