// Lesson 17: staff sign in with the email and password from lesson 5, the same as the API.

import { useState } from 'react';
import { router } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { Me, TokenResponse } from '@/api/types';
import { setSession } from '@/auth/session';
import { Button, EmptyState, ErrorText, Field, Screen } from '@/components/ui';

export default function StaffSignIn() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function signIn() {
    setBusy(true);
    setError(null);
    try {
      const tokens = await api<TokenResponse>('/api/v1/auth/login', {
        method: 'POST',
        body: { email: email.trim(), password },
        auth: false,
      });
      // Which institution? The token knows (lesson 6); /auth/me tells us its name and slug.
      const me = await api<Me>('/api/v1/auth/me', { bearer: tokens.accessToken });
      await setSession({
        kind: 'staff',
        email: me.email,
        slug: me.institution.slug,
        institutionName: me.institution.name,
        accessToken: tokens.accessToken,
        refreshToken: tokens.refreshToken,
      });
      router.dismiss();
      router.push('/staff');
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Screen>
      <EmptyState icon="staff" title="Staff sign in" message="Use the account your institution's owner invited you with." />
      <Field label="Email" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" autoComplete="email" textContentType="username" />
      <Field label="Password" value={password} onChangeText={setPassword} secureTextEntry autoComplete="password" textContentType="password" onSubmitEditing={signIn} />
      <ErrorText message={error} />
      <Button label="Sign in" onPress={signIn} busy={busy} disabled={!email.trim() || !password} />
    </Screen>
  );
}
