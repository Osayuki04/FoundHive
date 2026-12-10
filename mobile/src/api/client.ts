// Lesson 14: the ONE place the app talks to the server. Every screen goes through `api(...)`.
//
// Think of it as the PHP function you'd write once and include everywhere:
//   function api($path, $body) { $ch = curl_init(BASE . $path); ... }
// It adds the login token, turns error answers into an ApiError, and (lesson 15) quietly gets a
// new token when the old one has run out.

import { getSession, setSession } from '@/auth/session';
import type { TokenResponse } from './types';

/**
 * The server's address. It comes from mobile/.env.local (EXPO_PUBLIC_API_URL).
 * NOT localhost: on your phone, "localhost" means the phone itself.
 */
export const API_URL = (process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080').replace(/\/$/, '');

/** An error answer from the server, already turned into something we can show. */
export class ApiError extends Error {
  constructor(
    public readonly status: number,
    message: string,
    /** Lesson 2's validation errors: {"email": "That doesn't look like an email address"} */
    public readonly fieldErrors: Record<string, string> = {},
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

type Options = {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  /** A plain object is sent as JSON. FormData (a photo) is sent as it is. */
  body?: unknown;
  /** false for the endpoints that need no login (the public box). */
  auth?: boolean;
  /** Use this token instead of the saved one (only while signing in, before anything is saved). */
  bearer?: string;
};

export async function api<T>(path: string, options: Options = {}): Promise<T> {
  const first = await send(path, options);
  // 401 = "your token ran out". Get a new one with the refresh token, then try once more.
  if (first.status === 401 && options.auth !== false && (await refresh())) {
    return read<T>(await send(path, options));
  }
  return read<T>(first);
}

async function send(path: string, { method = 'GET', body, auth = true, bearer }: Options): Promise<Response> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  const token = bearer ?? (auth ? getSession()?.accessToken : undefined);
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  let payload: BodyInit | undefined;
  if (body instanceof FormData) {
    payload = body; // fetch writes the multipart Content-Type (with its boundary) itself
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }
  try {
    return await fetch(API_URL + path, { method, headers, body: payload });
  } catch {
    // No answer at all: wrong address, server not running, or phone on a different Wi-Fi.
    throw new ApiError(0, `Can't reach the server at ${API_URL}. Is it running, and is your phone on the same Wi-Fi?`);
  }
}

async function read<T>(response: Response): Promise<T> {
  if (response.status === 204) {
    return undefined as T;
  }
  const text = await response.text();
  const json = text ? JSON.parse(text) : undefined;
  if (!response.ok) {
    // Every error is "Problem Details" (lesson 2): {title, detail, errors}.
    const message = json?.detail ?? json?.title ?? `Something went wrong (${response.status})`;
    throw new ApiError(response.status, message, json?.errors ?? {});
  }
  return json as T;
}

/** Lesson 15: swap the refresh token for new tokens. false means "you'll have to sign in again". */
let refreshing: Promise<boolean> | null = null;

async function refresh(): Promise<boolean> {
  const session = getSession();
  if (!session) {
    return false;
  }
  // If three screens get 401 at once, only ask for new tokens once (a refresh token works once).
  refreshing ??= (async () => {
    try {
      const tokens = await read<TokenResponse>(
        await send('/api/v1/auth/refresh', { method: 'POST', body: { refreshToken: session.refreshToken }, auth: false }),
      );
      await setSession({ ...session, accessToken: tokens.accessToken, refreshToken: tokens.refreshToken });
      return true;
    } catch {
      await setSession(null);
      return false;
    } finally {
      refreshing = null;
    }
  })();
  return refreshing;
}
