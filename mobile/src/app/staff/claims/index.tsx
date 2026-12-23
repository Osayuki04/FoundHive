// Claims, waiting ones first. "Contested" means more than one person wants the item.

import { useCallback, useState } from 'react';
import { Text, View } from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ClaimStatus, ClaimSummary, Page } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Icon } from '@/components/Icon';
import { Choices, EmptyState, ErrorText, FadeIn, Pill, PressableScale, Screen, SkeletonList } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';
import { images } from '@/lib/images';
import { brand, radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

const STATUSES: ClaimStatus[] = ['SUBMITTED', 'APPROVED', 'REJECTED', 'COLLECTED', 'WITHDRAWN', 'EXPIRED'];

export default function ClaimsScreen() {
  return (
    <NeedsStaff>
      <Claims />
    </NeedsStaff>
  );
}

function Claims() {
  const s = useStyles();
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
        <EmptyState
          image={images.desk}
          title={status === 'SUBMITTED' ? 'All caught up' : 'Nothing to show'}
          message={status === 'SUBMITTED' ? 'No claims are waiting for a decision.' : undefined}
        />
      ) : (
        claims.map((claim, i) => (
          <FadeIn key={claim.id} index={i}>
            <PressableScale
              accessibilityLabel={`${claim.itemName}, claimed by ${claim.fullName}${claim.contested ? ', contested' : ''}`}
              onPress={() => router.push(`/staff/claims/${claim.id}`)}
              scaleTo={0.985}
              style={[s.card, claim.contested && s.contested]}
            >
              <View style={s.avatar}>
                <Text style={s.avatarText}>{claim.fullName.charAt(0).toUpperCase()}</Text>
              </View>
              <View style={s.flex}>
                <Text style={s.item} numberOfLines={1}>
                  {claim.itemName}
                </Text>
                <Text style={s.who} numberOfLines={1}>
                  {claim.fullName} · {formatDate(claim.createdAt)}
                </Text>
                <View style={s.pills}>
                  <Pill text={claim.status === 'SUBMITTED' ? 'To review' : nice(claim.status)} tone={claim.status === 'SUBMITTED' ? 'brand' : 'muted'} />
                  {claim.contested ? <Pill text="Contested" tone="highlight" /> : null}
                </View>
              </View>
              <Icon name="chevron" size={13} color={c.textTertiary} />
            </PressableScale>
          </FadeIn>
        ))
      )}
    </Screen>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  card: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg, borderRadius: radius.md, backgroundColor: c.card, borderWidth: 1, borderColor: c.border },
  contested: { borderColor: brand.pink, borderWidth: 1.5 },
  avatar: { width: 44, height: 44, borderRadius: 22, backgroundColor: brand.navy, alignItems: 'center', justifyContent: 'center' },
  avatarText: { ...type.headline, color: brand.onNavy },
  item: { ...type.headline, color: c.text },
  who: { ...type.footnote, color: c.textSecondary, marginTop: 2 },
  pills: { flexDirection: 'row', gap: space.xs, marginTop: space.sm },
}));
