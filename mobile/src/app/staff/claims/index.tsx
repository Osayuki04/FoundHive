// Lesson 17: claims waiting for a decision. "Contested" means more than one person wants the item.

import { useCallback, useState } from 'react';
import { StyleSheet, Text } from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ClaimStatus, ClaimSummary, Page } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Body, Card, Choices, ErrorText, Pill, Screen, colours } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';

const STATUSES: ClaimStatus[] = ['SUBMITTED', 'APPROVED', 'REJECTED', 'COLLECTED', 'WITHDRAWN', 'EXPIRED'];

export default function ClaimsScreen() {
  return (
    <NeedsStaff>
      <Claims />
    </NeedsStaff>
  );
}

function Claims() {
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  const [status, setStatus] = useState<ClaimStatus | null>('SUBMITTED');
  const [claims, setClaims] = useState<ClaimSummary[]>([]);
  const [error, setError] = useState<string | null>(null);

  useFocusEffect(
    useCallback(() => {
      const query = new URLSearchParams({ size: '50' });
      if (status) query.set('status', status);
      api<Page<ClaimSummary>>(`/api/v1/institutions/${slug}/claims?${query}`)
        .then((page) => setClaims(page.content))
        .catch((e: ApiError) => setError(e.message));
    }, [slug, status]),
  );

  return (
    <Screen>
      <Choices options={STATUSES} value={status} onChange={setStatus} label={nice} />
      <ErrorText message={error} />
      {claims.length === 0 ? <Body muted>Nothing to show.</Body> : null}
      {claims.map((claim) => (
        <Card key={claim.id} onPress={() => router.push(`/staff/claims/${claim.id}`)}>
          <Text style={styles.name}>{claim.itemName}</Text>
          <Body muted>
            {claim.fullName} · {formatDate(claim.createdAt)}
          </Body>
          <Pill text={nice(claim.status)} tone="brand" />
          {claim.contested ? <Pill text="Contested" tone="danger" /> : null}
        </Card>
      ))}
    </Screen>
  );
}

const styles = StyleSheet.create({
  name: { fontSize: 17, fontWeight: '600', color: colours.text },
});
