// Lesson 15: members of the public sign in with a 6-digit code sent by email (lesson 11).
// No password to forget. After signing in, we go back to where they were going (`next`).

import { useState } from 'react';
import { router, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { TokenResponse } from '@/api/types';
import { setSession } from '@/auth/session';
import { Body, Button, ErrorText, EmptyState, Field, Screen } from '@/components/ui';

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
      await setSession({ kind: 'claimant', email: email.trim(), accessToken: tokens.accessToken, refreshToken: tokens.refreshToken });
      // This screen is a sheet: close it, then carry on to where they were going.
      // The Activity and Account tabs are already underneath the sheet, so closing it is enough.
      router.dismiss();
      if (next && next !== '/me' && next !== '/account') {
        router.push(next as never);
      }
    });

  return (
    <Screen>
      <EmptyState
        icon={codeSent ? 'mail' : 'lock'}
        title={codeSent ? 'Check your email' : 'Sign in with your email'}
        message={
          codeSent
            ? `We sent a 6-digit code to ${email.trim()}. It works for 10 minutes.`
            : "We'll email you a code. No password needed."
        }
      />
      <Field
        label="Email address"
        value={email}
        onChangeText={setEmail}
        keyboardType="email-address"
        autoCapitalize="none"
        autoComplete="email"
        textContentType="emailAddress"
        editable={!codeSent}
        error={fieldErrors.email}
        onSubmitEditing={codeSent ? undefined : sendCode}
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
            textContentType="oneTimeCode"
            autoFocus
            error={fieldErrors.code}
          />
          <ErrorText message={error} />
          <Button label="Sign in" onPress={signIn} busy={busy} disabled={code.trim().length !== 6} />
          <Button label="Use a different email" kind="plain" onPress={() => setCodeSent(false)} />
        </>
      ) : (
        <>
          <ErrorText message={error} />
          <Button label="Email me a code" onPress={sendCode} busy={busy} disabled={!email.trim()} />
          <Body muted center>
            We only use your email for claims and lost reports.
          </Body>
        </>
      )}
    </Screen>
  );
}
