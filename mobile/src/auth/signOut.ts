// Lesson 15: signing out on this phone.

import { api } from '@/api/client';
import { forgetPush } from '@/notifications/push';
import { getSession, setSession } from './session';

export async function signOut(): Promise<void> {
  const session = getSession();
  await forgetPush();
  if (session) {
    try {
      // Tell the server to cross out the refresh token (lesson 6), so a stolen copy is useless.
      await api('/api/v1/auth/logout', { method: 'POST', body: { refreshToken: session.refreshToken }, auth: false });
    } catch {
      // Still sign out on the phone, even with no internet.
    }
  }
  await setSession(null);
}
