// Lesson 17: the owner is at the desk. They show their pickup code; staff check their photo ID.

import { useState } from 'react';
import { Switch, StyleSheet, View } from 'react-native';
import { api, ApiError } from '@/api/client';
import type { ClaimDetail } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Body, Button, Card, ErrorText, Field, Screen, Title } from '@/components/ui';

export default function PickupScreen() {
  return (
    <NeedsStaff>
      <Pickup />
    </NeedsStaff>
  );
}

function Pickup() {
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  const [code, setCode] = useState('');
  const [idChecked, setIdChecked] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState<ClaimDetail | null>(null);

  async function handOver() {
    setBusy(true);
    setError(null);
    try {
      setDone(
        await api<ClaimDetail>(`/api/v1/institutions/${slug}/pickups`, {
          method: 'POST',
          body: { code: code.trim(), idChecked },
        }),
      );
      setCode('');
      setIdChecked(false);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Screen>
      <Title>Hand over an item</Title>
      {done ? (
        <Card>
          <Body>
            Done: {done.item.name} was given to {done.fullName}.
          </Body>
        </Card>
      ) : null}
      <Field label="Pickup code" value={code} onChangeText={setCode} autoCapitalize="none" autoCorrect={false} />
      <View style={styles.row}>
        <Switch value={idChecked} onValueChange={setIdChecked} accessibilityLabel="I checked their photo ID" />
        <Body>I checked their photo ID, and the name matches the claim</Body>
      </View>
      <ErrorText message={error} />
      <Button label="Hand it over" busy={busy} disabled={!idChecked || !code.trim()} onPress={handOver} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingRight: 48 },
});
