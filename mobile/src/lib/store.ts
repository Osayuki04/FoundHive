// Small things this phone remembers between visits: whether onboarding was seen, and the boxes
// opened recently. Kept in SecureStore like the session, so there's one storage to think about.

import { useSyncExternalStore } from 'react';
import * as SecureStore from '@/lib/storage';

/** One box the person opened, so the home screen can offer it again. */
export interface RecentBox {
  code: string;
  name: string;
}

type State = { onboarded: boolean; recent: RecentBox[] };

const ONBOARDED_KEY = 'foundhive.onboarded';
const RECENT_KEY = 'foundhive.recentBoxes';
const MAX_RECENT = 5;

let state: State = { onboarded: false, recent: [] };
const listeners = new Set<() => void>();

function update(next: Partial<State>) {
  state = { ...state, ...next };
  listeners.forEach((listener) => listener());
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

/** Called once when the app starts. */
export async function loadStore(): Promise<void> {
  try {
    const [onboarded, recent] = await Promise.all([
      SecureStore.getItem(ONBOARDED_KEY),
      SecureStore.getItem(RECENT_KEY),
    ]);
    update({ onboarded: onboarded === 'yes', recent: recent ? (JSON.parse(recent) as RecentBox[]) : [] });
  } catch {
    update({ onboarded: false, recent: [] });
  }
}

export function useOnboarded(): boolean {
  return useSyncExternalStore(subscribe, () => state.onboarded, () => state.onboarded);
}

export async function setOnboarded(onboarded: boolean): Promise<void> {
  update({ onboarded });
  await (onboarded ? SecureStore.setItem(ONBOARDED_KEY, 'yes') : SecureStore.deleteItem(ONBOARDED_KEY));
}

export function useRecentBoxes(): RecentBox[] {
  return useSyncExternalStore(subscribe, () => state.recent, () => state.recent);
}

/** Puts this box at the top of the recent list (once), keeping the last few. */
export async function rememberBox(box: RecentBox): Promise<void> {
  const recent = [box, ...state.recent.filter((b) => b.code !== box.code)].slice(0, MAX_RECENT);
  update({ recent });
  await SecureStore.setItem(RECENT_KEY, JSON.stringify(recent));
}

export async function forgetRecentBoxes(): Promise<void> {
  update({ recent: [] });
  await SecureStore.deleteItem(RECENT_KEY);
}

// The name someone typed when they made their account, so logging in again on this phone still shows
// it on their profile. Email codes don't carry a name, and the server keeps none for visitors.
const NAMES_KEY = 'foundhive.names';

export async function rememberName(email: string, name: string): Promise<void> {
  const names = await readNames();
  names[email.toLowerCase()] = name;
  await SecureStore.setItem(NAMES_KEY, JSON.stringify(names));
}

export async function nameFor(email: string): Promise<string | null> {
  return (await readNames())[email.toLowerCase()] ?? null;
}

async function readNames(): Promise<Record<string, string>> {
  try {
    const saved = await SecureStore.getItem(NAMES_KEY);
    return saved ? (JSON.parse(saved) as Record<string, string>) : {};
  } catch {
    return {};
  }
}
