// Google and Microsoft sign-in send the person back to foundhive://auth-callback. The in-app browser
// catches that link and src/auth/oauth.ts finishes the sign-in. On Android the link can also reach the
// router, so this screen just steps back to wherever they were.

import { useEffect } from 'react';
import { router } from 'expo-router';

export default function AuthCallback() {
  useEffect(() => {
    if (router.canGoBack()) {
      router.back();
    } else {
      router.replace('/');
    }
  }, []);
  return null;
}
