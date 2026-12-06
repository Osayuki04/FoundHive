// Lesson 15: members of the public sign in with a 6-digit code sent by email (lesson 11).
// No password to forget. After signing in, we go back to where they were going (`next`).

import { useState } from 'react';
import { router, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { TokenResponse } from '@/api/types';
import { setSession } from '@/auth/session';
import { Body, Button, ErrorText, Field, Screen, Title } from '@/components/ui';

export default function SignIn() {
  const { next } = useLocalSearchParams<{ next?: string }>();
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [codeSent, setCodeSent] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  async function run(step: () => Promise<void>) {
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      await step();
    } catch (e) {
      if (e instanceof ApiError) {
        setError(e.message);
        setFieldErrors(e.fieldErrors);
      }
    } finally {
      setBusy(false);
    }
  }

  const sendCode = () =>
    run(async () => {
      await api('/api/v1/public/login-code', { method: 'POST', body: { email: email.trim() }, auth: false });
      setCodeSent(true);
    });

  const signIn = () =>
    run(async () => {
      const tokens = await api<TokenResponse>('/api/v1/public/login', {
        method: 'POST',
        body: { email: email.trim(), code: code.trim() },
        auth: false,
      });
      await setSession({ kind: 'claimant', email: email.trim(), ...pick(tokens) });
      router.replace((next ?? '/me') as never);
    });

  return (
    <Screen>
      <Title>{codeSent ? 'Check your email' : 'Sign in with your email'}</Title>
      <Body muted>
        {codeSent
          ? `We sent a 6-digit code to ${email}. It works for 10 minutes.`
          : "We'll email you a code. No password needed."}
      </Body>
      <Field
        label="Email address"
        value={email}
        onChangeText={setEmail}
        keyboardType="email-address"
        autoCapitalize="none"
        autoComplete="email"
        editable={!codeSent}
        error={fieldErrors.email}
      />
      {codeSent ? (
        <>
          <Field
            label="6-digit code"
            value={code}
            onChangeText={setCode}
            keyboardType="number-pad"
            maxLength={6}
            autoComplete="one-time-code"
            error={fieldErrors.code}
          />
          <ErrorText message={error} />
          <Button label="Sign in" onPress={signIn} busy={busy} />
          <Button label="Use a different email" kind="secondary" onPress={() => setCodeSent(false)} />
        </>
      ) : (
        <>
          <ErrorText message={error} />
          <Button label="Email me a code" onPress={sendCode} busy={busy} />
        </>
      )}
    </Screen>
  );
}

function pick(tokens: TokenResponse) {
  return { accessToken: tokens.accessToken, refreshToken: tokens.refreshToken };
}
