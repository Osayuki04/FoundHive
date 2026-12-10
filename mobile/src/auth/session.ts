// Lesson 15: who is signed in on this phone, kept in the phone's locked drawer (SecureStore).
//
// PHP keeps "who's logged in" in $_SESSION on the server. A phone app keeps its own tokens instead.
// SecureStore puts them in the iPhone Keychain / Android Keystore: encrypted, and other apps can't
// read them. Never use AsyncStorage for tokens: that's a plain file.

import { useSyncExternalStore } from 'react';
import * as SecureStore from 'expo-secure-store';

export type Session =
  | { kind: 'claimant'; email: string; accessToken: string; refreshToken: string }
  | { kind: 'staff'; email: string; slug: string; institutionName: string; accessToken: string; refreshToken: string };

const KEY = 'foundhive.session';

let current: Session | null = null;
let loaded = false;
const listeners = new Set<() => void>();

export function getSession(): Session | null {
  return current;
}

/** Save (or with null, forget) the session, and tell every screen that's watching. */
export async function setSession(session: Session | null): Promise<void> {
  current = session;
  if (session) {
    await SecureStore.setItemAsync(KEY, JSON.stringify(session));
  } else {
    await SecureStore.deleteItemAsync(KEY);
  }
  listeners.forEach((listener) => listener());
}

/** Called once when the app starts: read what we saved last time. */
export async function loadSession(): Promise<Session | null> {
  try {
    const saved = await SecureStore.getItemAsync(KEY);
    current = saved ? (JSON.parse(saved) as Session) : null;
  } catch {
    current = null;
  }
  loaded = true;
  listeners.forEach((listener) => listener());
  return current;
}

export function isSessionLoaded(): boolean {
  return loaded;
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

/** A screen that calls this re-draws itself when someone signs in or out. */
export function useSession(): Session | null {
  return useSyncExternalStore(subscribe, getSession, getSession);
}
