// The look of the whole app in one place: colours, type, spacing, corners and motion.
//
// The palette is the website's (DESIGN.md): a soft sky-blue ground with white cards, near-black type and buttons, and three
// loud colours that each have one job. Cyan is "find it", navy is "selected" and staff, pink is
// "this is mine" and the pickup ticket. Light is the default; dark mode keeps the same jobs on a night ground.

import { useSyncExternalStore } from 'react';
import { Appearance, Platform } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import * as storage from '@/lib/storage';

/** Brand colours that never change with light/dark mode. */
export const brand = {
  cyan: '#00A3D9',
  onCyan: '#04121C', // text on cyan: white fails contrast
  navy: '#0B3D91',
  onNavy: '#FFFFFF',
  pink: '#FF5CAE',
  onPink: '#2A0618',
  mist: '#EEF6FF',
  night: '#08090C',
  night2: '#0F1218',
  ice: '#D9FBFF',
  sky: '#47C6FF',
};

const light = {
  scheme: 'light' as 'light' | 'dark',
  background: '#D3EBF8', // a soft sky blue, never plain white
  grouped: '#D3EBF8', // behind grouped lists and cards
  card: '#FFFFFF', // cards stay white on the blue
  field: '#F4FAFE', // text boxes, search, chips, quiet tiles: near-white on the blue
  text: '#0A1630',
  textSecondary: '#3A4A6B',
  textTertiary: '#6B7A96',
  border: '#B9D9EE',
  primary: brand.navy, // main buttons: navy pills
  onPrimary: '#FFFFFF',
  accent: brand.cyan,
  onAccent: brand.onCyan,
  selected: brand.navy, // chips, tabs, links
  onSelected: '#FFFFFF',
  link: brand.navy,
  accentSoft: '#E8F4FC',
  highlight: brand.pink,
  onHighlight: brand.onPink,
  danger: '#B0124C',
  dangerSoft: '#FDEBF1',
  success: '#0E7A4B',
  successSoft: '#E5F6EE',
  overlay: 'rgba(8, 9, 12, 0.55)',
  tabBar: 'rgba(255, 255, 255, 0.96)',
};

const dark: typeof light = {
  scheme: 'dark',
  background: brand.night,
  grouped: brand.night,
  card: brand.night2,
  field: '#161B25',
  text: brand.ice,
  textSecondary: '#A9BCD6',
  textTertiary: '#7488A6',
  border: '#1E2533',
  primary: brand.sky, // bright sky pills with dark text
  onPrimary: brand.night,
  accent: brand.cyan,
  onAccent: brand.onCyan,
  selected: brand.sky,
  onSelected: brand.night,
  link: brand.sky,
  accentSoft: '#101C2E',
  highlight: brand.pink,
  onHighlight: brand.onPink,
  danger: '#FF7A9E',
  dangerSoft: '#2A0F18',
  success: '#4ADE80',
  successSoft: '#0E2318',
  overlay: 'rgba(0, 0, 0, 0.6)',
  tabBar: 'rgba(15, 18, 24, 0.96)',
};

export type Colours = typeof light;

/** Bricolage Grotesque for headings, Inter for everything else. Loaded in the root layout. */
export const fonts = {
  regular: 'Inter_400Regular',
  medium: 'Inter_500Medium',
  semibold: 'Inter_600SemiBold',
  bold: 'Inter_700Bold',
  display: 'BricolageGrotesque_800ExtraBold',
  displayBold: 'BricolageGrotesque_700Bold',
};

export const type = {
  hero: { fontFamily: fonts.display, fontSize: 40, lineHeight: 42, letterSpacing: -1.2 },
  largeTitle: { fontFamily: fonts.display, fontSize: 34, lineHeight: 38, letterSpacing: -0.9 },
  title1: { fontFamily: fonts.display, fontSize: 28, lineHeight: 32, letterSpacing: -0.6 },
  title2: { fontFamily: fonts.displayBold, fontSize: 22, lineHeight: 27, letterSpacing: -0.3 },
  title3: { fontFamily: fonts.displayBold, fontSize: 19, lineHeight: 24, letterSpacing: -0.2 },
  headline: { fontFamily: fonts.semibold, fontSize: 17, lineHeight: 22 },
  body: { fontFamily: fonts.regular, fontSize: 17, lineHeight: 24 },
  callout: { fontFamily: fonts.regular, fontSize: 16, lineHeight: 22 },
  subhead: { fontFamily: fonts.regular, fontSize: 15, lineHeight: 20 },
  footnote: { fontFamily: fonts.regular, fontSize: 13, lineHeight: 18 },
  caption: { fontFamily: fonts.medium, fontSize: 12, lineHeight: 16 },
  eyebrow: { fontFamily: fonts.semibold, fontSize: 12, lineHeight: 16, letterSpacing: 0.8 },
  code: { fontFamily: fonts.display, fontSize: 40, lineHeight: 44, letterSpacing: 4, fontVariant: ['tabular-nums' as const] },
} as const;

/** Everything sits on a 4-point grid. */
export const space = { xxs: 2, xs: 4, sm: 8, md: 12, lg: 16, xl: 24, xxl: 32, xxxl: 48 } as const;

/** Tiles 24, cards 14, controls fully round (DESIGN.md). */
export const radius = { sm: 10, card: 14, md: 18, tile: 24, full: 999 } as const;

/** The tab bar floats above the bottom edge as a rounded pill. This tall. */
export const TAB_BAR_HEIGHT = 66;

/** How far the floating tab bar sits above the bottom of the screen. */
export function tabBarBottom(insetBottom: number): number {
  return Math.max(insetBottom - 6, 12);
}

/** Room to leave under the last thing on a tab screen, so the floating bar never covers it. */
export function useTabBarSpace(): number {
  const insets = useSafeAreaInsets();
  return TAB_BAR_HEIGHT + tabBarBottom(insets.bottom) + space.xl;
}

/** Short and calm. Controls answer in 160ms; things arriving take a little longer. */
export const motion = { press: 160, enter: 280, stagger: 45 } as const;

// Light or dark is the person's choice (the switch on Profile), not the phone's. Light to start with.

export type AppearanceMode = 'light' | 'dark';

const APPEARANCE_KEY = 'foundhive.appearance';
let appearance: AppearanceMode = 'light';
const listeners = new Set<() => void>();

function apply(next: AppearanceMode) {
  appearance = next;
  // Keyboards, alerts and pickers follow along. The web preview has no such setting.
  if (Platform.OS !== 'web') Appearance.setColorScheme?.(next);
  listeners.forEach((listener) => listener());
}

/** Reads the saved choice. Called once when the app opens. */
export async function loadAppearance(): Promise<void> {
  apply((await storage.getItem(APPEARANCE_KEY)) === 'dark' ? 'dark' : 'light');
}

/** Switches the whole app to light or dark, and remembers it. */
export function setAppearance(next: AppearanceMode): void {
  apply(next);
  void storage.setItem(APPEARANCE_KEY, next);
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

/** The current choice. Re-renders when it changes. */
export function useAppearance(): AppearanceMode {
  return useSyncExternalStore(subscribe, () => appearance, () => appearance);
}

/** Colours for the chosen look. Re-renders when it changes. */
export function useColours(): Colours {
  return useAppearance() === 'dark' ? dark : light;
}
