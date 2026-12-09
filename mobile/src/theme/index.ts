// The look of the whole app in one place: colours, type, spacing and corners.
//
// Colours come from mobile/mobiledesign: "Halftone Cyan" for light mode and "Night Halftone" for
// dark mode. The app follows the phone's own light/dark setting.

import { useColorScheme } from 'react-native';

const light = {
  scheme: 'light' as 'light' | 'dark',
  background: '#FFFFFF',
  grouped: '#EEF6FF', // behind grouped lists and cards
  card: '#FFFFFF',
  text: '#0F1218',
  textSecondary: '#4B5A73',
  border: '#D3E2F4',
  primary: '#0B3D91', // buttons and links: deep navy, readable on white
  onPrimary: '#FFFFFF',
  accent: '#00A3D9', // icons, highlights, selected tab
  accentSoft: '#EEF6FF',
  highlight: '#FF5CAE', // small badges that should stand out
  danger: '#C4262E',
  success: '#1F7A3D',
  overlay: 'rgba(15, 18, 24, 0.55)',
};

const dark: typeof light = {
  scheme: 'dark',
  background: '#08090C',
  grouped: '#08090C',
  card: '#0F1218',
  text: '#D9FBFF',
  textSecondary: '#8FA3BF',
  border: '#1C2230',
  primary: '#47C6FF', // bright cyan buttons with dark text
  onPrimary: '#08090C',
  accent: '#47C6FF',
  accentSoft: '#101C2E',
  highlight: '#FF5CAE',
  danger: '#FF6B72',
  success: '#4ADE80',
  overlay: 'rgba(0, 0, 0, 0.6)',
};

export type Colours = typeof light;

/** Inter, loaded in the root layout. One family, four weights. */
export const fonts = {
  regular: 'Inter_400Regular',
  medium: 'Inter_500Medium',
  semibold: 'Inter_600SemiBold',
  bold: 'Inter_700Bold',
};

/** Apple's text styles (points), set in Inter. */
export const type = {
  largeTitle: { fontFamily: fonts.bold, fontSize: 34, lineHeight: 40 },
  title1: { fontFamily: fonts.bold, fontSize: 28, lineHeight: 34 },
  title2: { fontFamily: fonts.semibold, fontSize: 22, lineHeight: 28 },
  headline: { fontFamily: fonts.semibold, fontSize: 17, lineHeight: 22 },
  body: { fontFamily: fonts.regular, fontSize: 17, lineHeight: 24 },
  callout: { fontFamily: fonts.regular, fontSize: 16, lineHeight: 22 },
  subhead: { fontFamily: fonts.regular, fontSize: 15, lineHeight: 20 },
  footnote: { fontFamily: fonts.regular, fontSize: 13, lineHeight: 18 },
  caption: { fontFamily: fonts.medium, fontSize: 12, lineHeight: 16 },
} as const;

/** Everything sits on a 4-point grid. */
export const space = { xs: 4, sm: 8, md: 12, lg: 16, xl: 24, xxl: 32 } as const;

export const radius = { sm: 12, md: 21, full: 999 } as const;

/** Colours for the phone's current light/dark setting. Re-renders when it changes. */
export function useColours(): Colours {
  return useColorScheme() === 'dark' ? dark : light;
}
