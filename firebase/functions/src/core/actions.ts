import { CallableOptions, CallableRequest, onCall } from "firebase-functions/v2/https";
import { requestData } from "./auth";
import { failure } from "./errors";

/**
 * What the app asks a function of the backend to do: a handler of a callable, run by the function of
 * its theme. It reads its request as a callable would, its data being the `data` of the call.
 */
export type Action = (request: CallableRequest) => Promise<unknown>;

/**
 * The callable of a theme: one Cloud Function that runs the [actions] of a theme, so that a warm
 * instance serves all of them. The app calls it with `{ action, data }`; an unknown action is refused
 * as any invalid request. [options] are those of the function, such as the secrets its actions read.
 */
export function themed(actions: Record<string, Action>, options: CallableOptions = {}) {
  return onCall(options, async (request) => {
    const { action, data } = requestData(request);
    if (typeof action !== "string" || !Object.prototype.hasOwnProperty.call(actions, action)) {
      throw failure("invalid-argument", "INVALID_REQUEST", "This function has no such action");
    }
    return actions[action]({ ...request, data: data ?? null });
  });
}
