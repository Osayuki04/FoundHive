// Lesson 14: the first screen. Three ways in: scan a poster, type a code, or staff sign-in.

import { useState } from 'react';
import { router } from 'expo-router';
import { Body, Button, ErrorText, Field, Screen, Title } from '@/components/ui';
import { useSession } from '@/auth/session';
import { boxCodeFrom } from '@/lib/boxCode';

export default function Home() {
  const session = useSession();
  const [typed, setTyped] = useState('');
  const [error, setError] = useState<string | null>(null);

  function openTyped() {
    const code = boxCodeFrom(typed);
    if (!code) {
      setError('That code should be 10 letters and numbers, like k7Qm2xT9pa. It is under the QR code on the poster.');
      return;
    }
    setError(null);
    router.push(`/box/${code}`);
  }

  return (
    <Screen>
      <Title>Lost something?</Title>
      <Body muted>Scan the QR code on a FoundHive poster to see what has been handed in there.</Body>
      <Button label="Scan a QR code" onPress={() => router.push('/scan')} />

      <Field
        label="Or type the code under the QR code"
        value={typed}
        onChangeText={setTyped}
        autoCapitalize="none"
        autoCorrect={false}
        placeholder="k7Qm2xT9pa"
        onSubmitEditing={openTyped}
      />
      <ErrorText message={error} />
      <Button label="Open" kind="secondary" onPress={openTyped} />

      {session?.kind === 'claimant' ? (
        <Button label="My claims and reports" kind="secondary" onPress={() => router.push('/me')} />
      ) : null}

      {session?.kind === 'staff' ? (
        <Button label={`Staff: ${session.institutionName}`} kind="secondary" onPress={() => router.push('/staff')} />
      ) : (
        <Button label="I work at the desk" kind="secondary" onPress={() => router.push('/staff/sign-in')} />
      )}
    </Screen>
  );
}
