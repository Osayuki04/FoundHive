// "I have an invitation": the code from the invitation email, a name and a password make the
// staff account (InvitationService.accept). Then they sign in like everyone else.

import { useState } from 'react';
import { Text, View } from 'react-native';
import { router } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { Message } from '@/api/types';
import { Button, ErrorText, FadeIn, Field, Screen } from '@/components/ui';
import { space, type } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function JoinScreen() {
  const s = useStyles();
  const [token, setToken] = useState('');
  const [name, setName] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [joined, setJoined] = useState(false);

  async function join() {
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      await api<Message>('/api/v1/invitations/accept', {
        method: 'POST',
        auth: false,
        body: { token: token.trim(), yourName: name.trim(), password },
      });
      setJoined(true);
    } catch (e) {
      if (e instanceof ApiError) {
        setFieldErrors(e.fieldErrors);
        setError(Object.keys(e.fieldErrors).length ? null : e.message);
      } else {
        setError('Something went wrong.');
      }
    } finally {
      setBusy(false);
    }
  }

  if (joined) {
    return (
      <Screen>
        <FadeIn style={s.head}>
          <Text style={s.title} accessibilityRole="header">
            You&apos;re in
          </Text>
          <Text style={s.lede}>Sign in with your email and new password.</Text>
        </FadeIn>
        <Button label="Sign in" icon="arrow" onPress={() => router.replace('/staff/sign-in')} />
      </Screen>
    );
  }

  return (
    <Screen>
      <View style={s.head}>
        <Text style={s.title} accessibilityRole="header">
          Join your team
        </Text>
        <Text style={s.lede}>Paste the code from your invitation email.</Text>
      </View>
      <Field label="Invitation code" value={token} onChangeText={setToken} autoCapitalize="none" autoCorrect={false} error={fieldErrors.token} />
      <Field label="Your name" value={name} onChangeText={setName} autoComplete="name" textContentType="name" error={fieldErrors.yourName} />
      <Field
        label="Choose a password"
        hint="At least 12 characters."
        value={password}
        onChangeText={setPassword}
        secureTextEntry
        revealable
        autoComplete="new-password"
        textContentType="newPassword"
        error={fieldErrors.password}
      />
      <ErrorText message={error} />
      <Button label="Join" onPress={join} busy={busy} disabled={!token.trim() || !name.trim() || password.length < 12} />
    </Screen>
  );
}

const useStyles = makeStyles((c) => ({
  head: { gap: space.sm },
  title: { ...type.title1, color: c.text },
  lede: { ...type.body, color: c.textSecondary },
}));
