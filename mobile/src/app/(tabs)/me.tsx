// Lesson 16: everything this person has asked for: claims (with the pickup code) and lost reports.

import { useCallback, useState } from 'react';
import { Alert, Text, View } from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ClaimStatus, LostReport, MyClaim, PickupCode } from '@/api/types';
import { useSession } from '@/auth/session';
import {
  Body,
  Button,
  Card,
  Choices,
  EmptyState,
  ErrorText,
  Heading,
  LargeTitle,
  Pill,
  Screen,
  SkeletonList,
} from '@/components/ui';
import { formatDate, nice } from '@/lib/format';
import { radius, space, type } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

type View_ = 'claims' | 'reports';

export default function Activity() {
  const session = useSession();
  if (session?.kind !== 'claimant') {
    return (
      <Screen grouped topInset>
        <LargeTitle title="Activity" />
        <EmptyState
          icon="activity"
          title="Your claims live here"
          message="Sign in with your email to claim items, report something lost and get a pickup code. No password needed."
          action={<Button label="Sign in with email" icon="mail" onPress={() => router.push('/sign-in?next=/me')} />}
        />
      </Screen>
    );
  }
  return <SignedIn />;
}

function SignedIn() {
  const s = useStyles();
  const [showing, setShowing] = useState<View_>('claims');
  const [claims, setClaims] = useState<MyClaim[] | null>(null);
  const [reports, setReports] = useState<LostReport[] | null>(null);
  const [codes, setCodes] = useState<Record<string, PickupCode>>({});
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setError(null);
    try {
      const [myClaims, myReports] = await Promise.all([
        api<MyClaim[]>('/api/v1/public/me/claims'),
        api<LostReport[]>('/api/v1/public/me/lost-reports'),
      ]);
      setClaims(myClaims);
      setReports(myReports);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
  }, []);

  // Runs every time this tab comes into view, so it's fresh after sending a claim.
  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  async function showPickupCode(claim: MyClaim) {
    try {
      const code = await api<PickupCode>(`/api/v1/public/boxes/${claim.boxCode}/claims/${claim.id}/pickup-code`, {
        method: 'POST',
      });
      setCodes((before) => ({ ...before, [claim.id]: code }));
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
  }

  function withdraw(claim: MyClaim) {
    // A real "are you sure?" box, because it can't be undone.
    Alert.alert('Withdraw this claim?', `You're saying ${claim.itemName} isn't yours after all.`, [
      { text: 'Keep it', style: 'cancel' },
      {
        text: 'Withdraw',
        style: 'destructive',
        onPress: async () => {
          await api(`/api/v1/public/boxes/${claim.boxCode}/claims/${claim.id}/withdraw`, { method: 'POST' }).catch(
            (e: ApiError) => setError(e.message),
          );
          load();
        },
      },
    ]);
  }

  async function closeReport(report: LostReport) {
    await api(`/api/v1/public/me/lost-reports/${report.id}/close`, { method: 'POST' }).catch((e: ApiError) =>
      setError(e.message),
    );
    load();
  }

  const openClaims = claims?.filter((c) => c.status === 'SUBMITTED' || c.status === 'APPROVED').length ?? 0;

  return (
    <Screen grouped topInset>
      <LargeTitle title="Activity" subtitle={openClaims > 0 ? `${openClaims} open claim${openClaims === 1 ? '' : 's'}` : undefined} />
      <Choices<View_>
        options={['claims', 'reports']}
        value={showing}
        onChange={(v) => v && setShowing(v)}
        label={(v) => (v === 'claims' ? `Claims${claims ? ` (${claims.length})` : ''}` : `Lost reports${reports ? ` (${reports.length})` : ''}`)}
      />
      <ErrorText message={error} />

      {showing === 'claims' ? (
        claims === null ? (
          <SkeletonList rows={3} />
        ) : claims.length === 0 ? (
          <EmptyState
            icon="check"
            title="No claims yet"
            message="Find your item in a box and tap “This is mine”."
            action={<Button label="Find a place" icon="search" kind="secondary" onPress={() => router.push('/institutions')} />}
          />
        ) : (
          claims.map((claim) => (
            <Card key={claim.id}>
              <View style={s.cardTop}>
                <View style={s.flex}>
                  <Heading>{claim.itemName}</Heading>
                  <Text style={s.meta}>
                    {claim.institutionName} · {formatDate(claim.createdAt)}
                  </Text>
                </View>
                <Pill text={nice(claim.status)} tone={toneFor(claim.status)} />
              </View>
              {claim.status === 'APPROVED' && claim.pickupBy ? (
                <Body>Collect it by {formatDate(claim.pickupBy)}. Bring photo ID.</Body>
              ) : null}
              {claim.status === 'SUBMITTED' ? <Body muted>The desk is checking your description.</Body> : null}
              {claim.decisionReason ? <Body muted>{claim.decisionReason}</Body> : null}
              {codes[claim.id] ? (
                <View style={s.codeBox} accessible accessibilityLabel={`Pickup code ${codes[claim.id].code.split('').join(' ')}`}>
                  <Text style={s.codeLabel}>SHOW THIS AT THE DESK</Text>
                  <Text style={s.code} selectable>
                    {codes[claim.id].code}
                  </Text>
                </View>
              ) : null}
              {claim.status === 'APPROVED' && !codes[claim.id] ? (
                <Button label="Show my pickup code" icon="handover" onPress={() => showPickupCode(claim)} />
              ) : null}
              {claim.status === 'SUBMITTED' || claim.status === 'APPROVED' ? (
                <Button label="Withdraw claim" kind="plain" onPress={() => withdraw(claim)} />
              ) : null}
            </Card>
          ))
        )
      ) : reports === null ? (
        <SkeletonList rows={3} />
      ) : reports.length === 0 ? (
        <EmptyState
          icon="bell"
          title="No lost reports"
          message="Report something lost in a box, and we'll tell you if it's handed in."
        />
      ) : (
        reports.map((report) => (
          <Card key={report.id}>
            <View style={s.cardTop}>
              <View style={s.flex}>
                <Heading>{nice(report.category)}</Heading>
                <Text style={s.meta}>Lost {formatDate(report.dateLost)}</Text>
              </View>
              <Pill text={nice(report.status)} tone={report.status === 'OPEN' ? 'brand' : 'muted'} />
            </View>
            <Body>{report.description}</Body>
            {report.possibleMatches.length > 0 ? (
              <Pill text={`${report.possibleMatches.length} possible match${report.possibleMatches.length === 1 ? '' : 'es'}`} tone="highlight" />
            ) : null}
            {report.status === 'OPEN' ? (
              <Button label="I found it, close this" kind="plain" onPress={() => closeReport(report)} />
            ) : null}
          </Card>
        ))
      )}
    </Screen>
  );
}

function toneFor(status: ClaimStatus) {
  if (status === 'APPROVED' || status === 'COLLECTED') return 'good' as const;
  if (status === 'REJECTED' || status === 'EXPIRED') return 'danger' as const;
  if (status === 'SUBMITTED') return 'brand' as const;
  return 'muted' as const;
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  cardTop: { flexDirection: 'row', alignItems: 'flex-start', gap: space.md },
  meta: { ...type.footnote, color: c.textSecondary, marginTop: 2 },
  codeBox: { alignItems: 'center', gap: space.xs, padding: space.lg, borderRadius: radius.sm, backgroundColor: c.accentSoft },
  codeLabel: { ...type.caption, color: c.textSecondary },
  code: { ...type.largeTitle, color: c.text, fontVariant: ['tabular-nums'] },
}));
