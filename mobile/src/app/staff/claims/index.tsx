// Lesson 17: claims waiting for a decision. "Contested" means more than one person wants the item.

import { useCallback, useState } from 'react';
import { router, useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ClaimStatus, ClaimSummary, Page } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Choices, EmptyState, ErrorText, Pill, Row, Screen, Section, SkeletonList } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';
import { useColours } from '@/theme';

const STATUSES: ClaimStatus[] = ['SUBMITTED', 'APPROVED', 'REJECTED', 'COLLECTED', 'WITHDRAWN', 'EXPIRED'];

export default function ClaimsScreen() {
  return (
    <NeedsStaff>
      <Claims />
    </NeedsStaff>
  );
}

function Claims() {
  const c = useColours();
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  const [status, setStatus] = useState<ClaimStatus | null>('SUBMITTED');
  const [claims, setClaims] = useState<ClaimSummary[] | null>(null);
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
    <Screen grouped>
      <Choices options={STATUSES} value={status} onChange={setStatus} label={(v) => (v === 'SUBMITTED' ? 'To review' : nice(v))} allLabel="All" />
      <ErrorText message={error} />
      {claims === null ? (
        <SkeletonList rows={4} />
      ) : claims.length === 0 ? (
        <EmptyState icon="claims" title="Nothing to show" message={status === 'SUBMITTED' ? 'No claims are waiting for a decision.' : undefined} />
      ) : (
        <Section>
          {claims.map((claim) => (
            <Row
              key={claim.id}
              icon={claim.contested ? 'error' : 'claims'}
              iconTint={claim.contested ? c.highlight : c.primary}
              title={claim.itemName}
              subtitle={`${claim.fullName} · ${formatDate(claim.createdAt)}${claim.contested ? ' · contested' : ''}`}
              right={<Pill text={nice(claim.status)} tone={claim.status === 'SUBMITTED' ? 'brand' : 'muted'} />}
              onPress={() => router.push(`/staff/claims/${claim.id}`)}
            />
          ))}
        </Section>
      )}
    </Screen>
  );
}
