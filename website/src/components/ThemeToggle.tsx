'use client';

import { Moon, Sun } from 'lucide-react';

export const THEME_KEY = 'foundhive-theme';

/**
 * Light or dark. Light is the default; the choice is kept in localStorage and put on <html> as
 * data-theme, which the styles read. The script in layout.tsx applies it before the page paints.
 * Both icons are drawn and CSS shows the right one, so the button looks right before React starts.
 */
export function ThemeToggle() {
  function toggle() {
    const root = document.documentElement;
    const next = root.dataset.theme === 'dark' ? 'light' : 'dark';
    if (next === 'dark') root.dataset.theme = 'dark';
    else delete root.dataset.theme;
    try {
      localStorage.setItem(THEME_KEY, next);
    } catch {
      // Private browsing can refuse storage. The switch still works for this visit.
    }
  }

  return (
    <button type="button" className="theme-toggle" onClick={toggle} aria-label="Switch between light and dark mode">
      <Moon className="theme-toggle__moon" size={19} strokeWidth={2.2} aria-hidden="true" />
      <Sun className="theme-toggle__sun" size={19} strokeWidth={2.2} aria-hidden="true" />
    </button>
  );
}
