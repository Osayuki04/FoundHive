// Claims: everything this person has asked for. Claims show where they're up to, and an approved
// claim opens into a pickup ticket. Lost reports show any possible matches.

import { useCallback, useState } from 'react';
import { Alert, Text, View } from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ClaimStatus, LostReport, MyClaim, PickupCode } from '@/api/types';
import { useSession } from '@/auth/session';
import { Icon } from '@/components/Icon';
import { Ticket } from '@/components/Ticket';
import {
  Button,
  Card,
  EmptyState,
  ErrorText,
  FadeIn,
  LargeTitle,
  Pill,
  Screen,
  Segmented,
  SkeletonList,
  type Tone,
} from '@/components/ui';
import { formatDate, nice } from '@/lib/format';
import { images } from '@/lib/images';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

type Showing = 'claims' | 'reports';

export default function Activity() {
  const session = useSession();
  if (session?.kind !== 'claimant') {
    return (
      <Screen topInset tab>
        <LargeTitle title="Claims" />
        <EmptyState
          image={images.flatlay}
          title="Your claims live here"
          action={
            <>
              <Button label="Sign up" onPress={() => router.push('/sign-up?next=/me')} />
              <Button label="Log in" kind="secondary" onPress={() => router.push('/sign-in?next=/me')} />
            </>
          }
        />
      </Screen>
    );
  }
  return <SignedIn />;
}

function SignedIn() {
  const [showing, setShowing] = useState<Showing>('claims');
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
    Alert.alert('Withdraw this claim?', `You’re saying ${claim.itemName} isn’t yours after all.`, [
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
    <Screen grouped topInset tab>
      <LargeTitle title="Claims" subtitle={openClaims > 0 ? `${openClaims} open` : undefined} />
      <Segmented<Showing>
        options={['claims', 'reports']}
        value={showing}
        onChange={setShowing}
        label={(v) => (v === 'claims' ? `Claims${claims ? ` · ${claims.length}` : ''}` : `Lost${reports ? ` · ${reports.length}` : ''}`)}
      />
      <ErrorText message={error} />

      {showing === 'claims' ? (
        claims === null ? (
          <SkeletonList rows={3} />
        ) : claims.length === 0 ? (
          <EmptyState
            image={images.desk}
            title="No claims yet"
            action={<Button label="Search" icon="search" kind="secondary" onPress={() => router.push('/institutions')} />}
          />
        ) : (
          claims.map((claim, i) => (
            <FadeIn key={claim.id} index={i}>
              <ClaimCard claim={claim} code={codes[claim.id]} onShowCode={() => showPickupCode(claim)} onWithdraw={() => withdraw(claim)} />
            </FadeIn>
          ))
        )
      ) : reports === null ? (
        <SkeletonList rows={3} />
      ) : reports.length === 0 ? (
        <EmptyState image={images.shelf} title="No lost reports" />
      ) : (
        reports.map((report, i) => (
          <FadeIn key={report.id} index={i}>
            <ReportCard report={report} onClose={() => closeReport(report)} />
          </FadeIn>
        ))
      )}
    </Screen>
  );
}

function ClaimCard({ claim, code, onShowCode, onWithdraw }: { claim: MyClaim; code?: PickupCode; onShowCode: () => void; onWithdraw: () => void }) {
  const s = useStyles();
  const open = claim.status === 'SUBMITTED' || claim.status === 'APPROVED';

  if (code) {
    return (
      <View style={s.ticketWrap}>
        <Ticket itemName={claim.itemName} place={claim.institutionName} code={code.code} collectBy={formatDate(code.pickupBy ?? claim.pickupBy)} />
        <Button label="Withdraw" kind="plain" onPress={onWithdraw} />
      </View>
    );
  }

  return (
    <Card style={claim.status === 'APPROVED' ? s.approved : undefined}>
      <View style={s.cardTop}>
        <View style={s.flex}>
          <Text style={s.name}>{claim.itemName}</Text>
          <Text style={s.meta}>
            {claim.institutionName} · {formatDate(claim.createdAt)}
          </Text>
        </View>
        <Pill text={claimLabel(claim.status)} tone={toneFor(claim.status)} />
      </View>
      {claim.status === 'SUBMITTED' || claim.status === 'APPROVED' || claim.status === 'COLLECTED' ? <Tracker status={claim.status} /> : null}
      {claim.status === 'APPROVED' && claim.pickupBy ? (
        <Text style={s.line}>Collect by {formatDate(claim.pickupBy)}</Text>
      ) : null}
      {claim.decisionReason ? <Text style={s.reason}>“{claim.decisionReason}”</Text> : null}
      {claim.status === 'APPROVED' ? <Button label="Pickup code" kind="highlight" icon="ticket" onPress={onShowCode} /> : null}
      {open ? <Button label="Withdraw" kind="plain" onPress={onWithdraw} /> : null}
    </Card>
  );
}

/** Sent → Approved → Collected, with the current step filled in. */
function Tracker({ status }: { status: ClaimStatus }) {
  const s = useStyles();
  const c = useColours();
  const steps = ['Sent', 'Approved', 'Collected'];
  const at = status === 'SUBMITTED' ? 0 : status === 'APPROVED' ? 1 : 2;
  return (
    <View style={s.tracker} accessible accessibilityLabel={`Step ${at + 1} of 3: ${steps[at]}`}>
      {steps.map((step, i) => (
        <View key={step} style={s.trackStep}>
          <View style={[s.trackBar, i <= at && { backgroundColor: i === at && status === 'APPROVED' ? c.highlight : c.selected }]} />
          <Text style={[s.trackText, i <= at && s.trackTextOn]}>{step}</Text>
        </View>
      ))}
    </View>
  );
}

function ReportCard({ report, onClose }: { report: LostReport; onClose: () => void }) {
  const s = useStyles();
  const c = useColours();
  const matches = report.possibleMatches.length;
  return (
    <Card>
      <View style={s.cardTop}>
        <View style={s.reportIcon}>
          <Icon name={report.category} size={18} color={c.selected} />
        </View>
        <View style={s.flex}>
          <Text style={s.name}>{nice(report.category)}</Text>
          <Text style={s.meta}>Lost {formatDate(report.dateLost)}</Text>
        </View>
        <Pill text={report.status === 'OPEN' ? 'Watching' : 'Closed'} tone={report.status === 'OPEN' ? 'brand' : 'muted'} />
      </View>
      <Text style={s.line}>{report.description}</Text>
      {matches > 0 ? <Pill text={`${matches} possible match${matches === 1 ? '' : 'es'}`} tone="highlight" /> : null}
      {report.status === 'OPEN' ? <Button label="Found it" kind="plain" onPress={onClose} /> : null}
    </Card>
  );
}

function claimLabel(status: ClaimStatus) {
  return status === 'SUBMITTED' ? 'Checking' : nice(status);
}

function toneFor(status: ClaimStatus): Tone {
  if (status === 'APPROVED') return 'highlight';
  if (status === 'COLLECTED') return 'good';
  if (status === 'REJECTED' || status === 'EXPIRED') return 'danger';
  if (status === 'SUBMITTED') return 'brand';
  return 'muted';
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  approved: { borderColor: c.highlight, borderWidth: 1.5 },
  ticketWrap: { gap: space.xs },
  cardTop: { flexDirection: 'row', alignItems: 'flex-start', gap: space.md },
  name: { ...type.title3, color: c.text },
  meta: { ...type.footnote, color: c.textSecondary, marginTop: 2 },
  line: { ...type.subhead, color: c.textSecondary },
  reason: { ...type.subhead, color: c.text, fontStyle: 'italic' },
  tracker: { flexDirection: 'row', gap: space.xs, marginVertical: space.xs },
  trackStep: { flex: 1, gap: 6 },
  trackBar: { height: 4, borderRadius: 2, backgroundColor: c.border },
  trackText: { ...type.caption, color: c.textTertiary },
  trackTextOn: { color: c.text, fontFamily: type.headline.fontFamily },
  reportIcon: { width: 36, height: 36, borderRadius: radius.full, backgroundColor: c.accentSoft, alignItems: 'center', justifyContent: 'center' },
}));
