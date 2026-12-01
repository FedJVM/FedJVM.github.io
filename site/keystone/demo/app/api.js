import { activity } from "./activity.js";

const DEFAULT_KEYSTONE_ORIGIN = "http://localhost:8080";
const SERVER_QUERY_PARAMETER = "server";
const LOCAL_HOST_PATTERN = /^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?$/;
const PROBE_PATH = "/rules";
const PROBE_TIMEOUT_MS = 2500;
export const UNREACHABLE_RULE_ID = "KEYSTONE_UNREACHABLE";

const API_PATH = "/api/v1";
export const KEYSTONE_ORIGIN = chooseKeystoneOrigin();
export const API_ROOT = `${KEYSTONE_ORIGIN}${API_PATH}`;

export class KeystoneUnreachable extends Error {
  constructor() {
    super(`Keystone is not running at ${KEYSTONE_ORIGIN}.`);
    this.status = 0;
    this.ruleId = UNREACHABLE_RULE_ID;
    this.level = null;
    this.detail = this.message;
  }
}

export async function keystoneFetch(url, options = {}) {
  try {
    return await fetch(url, options);
  } catch (failure) {
    if (failure?.name === "AbortError") throw failure;
    throw new KeystoneUnreachable();
  }
}

export async function probeKeystone() {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), PROBE_TIMEOUT_MS);
  try {
    const response = await fetch(API_ROOT + PROBE_PATH, { signal: controller.signal });
    return response.ok;
  } catch {
    return false;
  } finally {
    clearTimeout(timer);
  }
}

function chooseKeystoneOrigin() {
  const requested = new URLSearchParams(location.search).get(SERVER_QUERY_PARAMETER)?.replace(/\/+$/, "");
  return requested && LOCAL_HOST_PATTERN.test(requested) ? requested : DEFAULT_KEYSTONE_ORIGIN;
}

export class ApiProblem extends Error {
  constructor(status, problem) {
    super(problem?.detail ?? `HTTP ${status}`);
    this.status = status;
    this.ruleId = problem?.ruleId ?? null;
    this.level = problem?.level ?? null;
    this.title = problem?.title ?? null;
  }
}

export const credentials = {
  player: (token) => ({ Authorization: `Bearer ${token}` }),
  partner: (apiKey) => ({ "X-Partner-Key": apiKey }),
  developer: (apiKey) => ({ "X-Developer-Key": apiKey }),
  operator: (operatorKey) => ({ "X-Operator-Key": operatorKey }),
};

export async function call(method, path, { body, headers = {}, isQuiet = false } = {}) {
  const startedAt = performance.now();
  const response = await keystoneFetch(API_ROOT + path, {
    method,
    headers: { "Content-Type": "application/json", ...headers },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  const payload = text ? parseJson(text) : null;
  if (!isQuiet) {
    activity.attachCall({
      method,
      path: API_PATH + path,
      status: response.status,
      elapsedMs: Math.round(performance.now() - startedAt),
      credential: describeCredential(headers),
      requestBody: body,
      responseBody: payload,
    });
  }
  if (!response.ok) {
    throw new ApiProblem(response.status, payload);
  }
  return payload;
}

function describeCredential(headers) {
  if (headers.Authorization) return "player session token";
  if (headers["X-Partner-Key"]) return "partner API key";
  if (headers["X-Developer-Key"]) return "developer API key";
  if (headers["X-Operator-Key"]) return "operator key";
  return "no credential";
}

function parseJson(text) {
  try {
    return JSON.parse(text);
  } catch {
    return { detail: text };
  }
}
