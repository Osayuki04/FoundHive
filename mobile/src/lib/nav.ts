// Small navigation helpers shared by screens.

import { router } from 'expo-router';

/** Back to the previous screen, or Home when this screen was opened straight from a link. */
export function goBack() {
  if (router.canGoBack()) {
    router.back();
  } else {
    router.replace('/');
  }
}
