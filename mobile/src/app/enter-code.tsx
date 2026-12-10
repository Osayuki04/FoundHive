// Type the 10-letter code printed under a poster's QR code. We check it with the server first, so a
// typo gets a clear message here instead of an empty box.

import { useState } from 'react';
import { router } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { PublicBox } from '@/api/types';
import { Body, Button, Field, Screen } from '@/components/ui';
import { boxCodeFrom } from '@/lib/boxCode';

export default function EnterCode() {
  const [typed, setTyped] = useState('');
  const [error, setError] = useState<string | undefined>();
  const [busy, setBusy] = useState(false);

  async function open() {
    const code = boxCodeFrom(typed);
    if (!code) {
      setError('Codes are 10 letters and numbers, like k7Qm2xT9pa. Check capitals: they matter.');
      return;
    }
    setBusy(true);
    setError(undefined);
    try {
      await api<PublicBox>(`/api/v1/public/boxes/${code}`, { auth: false });
      router.dismiss();
      router.push(`/box/${code}`);
    } catch (e) {
      setError(e instanceof ApiError && e.status === 404 ? 'No box has that code. Check each letter against the poster.' : (e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <Screen>
      <Body muted>The code is printed under the QR code on the lost property poster.</Body>
      <Field
        label="Box code"
        value={typed}
        onChangeText={(text) => {
          setTyped(text);
          setError(undefined);
        }}
        autoCapitalize="none"
        autoCorrect={false}
        autoFocus
        placeholder="k7Qm2xT9pa"
        maxLength={60}
        returnKeyType="go"
        onSubmitEditing={open}
        error={error}
      />
      <Button label="Open box" onPress={open} busy={busy} disabled={!typed.trim()} />
      <Button label="Search by name instead" kind="plain" onPress={() => { router.dismiss(); router.push('/institutions'); }} />
    </Screen>
  );
}
