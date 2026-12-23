// Deciding a claim. The claimant's words on top, the private notebook underneath, so staff can
// compare them. Approving needs nothing else; turning down needs a reason the claimant will read.

import { useCallback, useState } from 'react';
import { Alert, Text, View } from 'react-native';
import { router, useFocusEffect, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ClaimDetail } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Icon, type IconName } from '@/components/Icon';
import { ItemPhoto } from '@/components/ItemCard';
import { Button, ErrorText, Eyebrow, FadeIn, Field, Loading, Pill, Screen } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';
import { brand, radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function ClaimDetailScreen() {
  return (
    <NeedsStaff>
      <ClaimReview />
    </NeedsStaff>
  );
}

function ClaimReview() {
  const s = useStyles();
  const c = useColours();
  const { id } = useLocalSearchParams<{ id: string }>();
  const session = useSession();
  const base = `/api/v1/institutions/${session?.kind === 'staff' ? session.slug : ''}/claims/${id}`;
  const [claim, setClaim] = useState<ClaimDetail | null>(null);
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useFocusEffect(
    useCallback(() => {
      api<ClaimDetail>(base).then(setClaim).catch((e: ApiError) => setError(e.message));
    }, [base]),
  );

  async function decide(decision: 'approve' | 'reject') {
    setBusy(true);
    setError(null);
    try {
      await api(`${base}/${decision}`, {
        method: 'POST',
        body: { version: claim?.version, reason: reason.trim() || null },
      });
      router.back();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  }

  // Turning a claim down can't be undone, so ask first.
  function confirmReject() {
    if (!reason.trim()) {
      setError('Write a reason first. The claimant will read it.');
      return;
    }
    Alert.alert('Turn this claim down?', `${claim?.fullName} will be told: “${reason.trim()}”`, [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Turn down', style: 'destructive', onPress: () => decide('reject') },
    ]);
  }

  if (!claim) {
    return error ? (
      <Screen grouped>
        <ErrorText message={error} />
      </Screen>
    ) : (
      <Loading />
    );
  }
  const waiting = claim.status === 'SUBMITTED';
  const reported = claim.reportsBeforeItWasFound.length;
  return (
    <Screen
      footer={
        waiting ? (
          <View style={s.pair}>
            <Button label="Turn down" kind="danger" busy={busy} onPress={confirmReject} style={s.flex} />
            <Button label="Approve" icon="check" busy={busy} onPress={() => decide('approve')} style={s.flex} />
          </View>
        ) : undefined
      }
    >
      <FadeIn style={s.itemRow}>
        <ItemPhoto item={claim.item} size={24} style={s.thumb} />
        <View style={s.flex}>
          <Text style={s.itemName} numberOfLines={2}>
            {claim.item.name}
          </Text>
          <Text style={s.itemMeta}>Found {formatDate(claim.item.dateFound)}</Text>
        </View>
        <Pill text={waiting ? 'To review' : nice(claim.status)} tone={waiting ? 'brand' : 'muted'} />
      </FadeIn>

      {claim.otherOpenClaims > 0 ? (
        <View style={s.contested}>
          <Icon name="error" size={18} color={brand.onPink} />
          <Text style={s.contestedText}>
            {claim.otherOpenClaims === 1 ? 'Someone else has also claimed this item.' : `${claim.otherOpenClaims} other people have also claimed this item.`}
          </Text>
        </View>
      ) : null}

      <FadeIn index={1} style={s.block}>
        <Eyebrow>What they say</Eyebrow>
        <View style={s.quote}>
          <Text style={s.quoteText}>“{claim.description}”</Text>
          {claim.whereLost ? <Text style={s.quoteMeta}>Lost at: {claim.whereLost}</Text> : null}
          <View style={s.who}>
            <View style={s.avatar}>
              <Text style={s.avatarText}>{claim.fullName.charAt(0).toUpperCase()}</Text>
            </View>
            <View style={s.flex}>
              <Text style={s.whoName}>{claim.fullName}</Text>
              <Text style={s.whoMeta} numberOfLines={1}>
                {claim.claimantEmail}
                {claim.phone ? ` · ${claim.phone}` : ''}
              </Text>
            </View>
          </View>
        </View>
      </FadeIn>

      <FadeIn index={2} style={s.private}>
        <View style={s.privateHead}>
          <Icon name="lock" size={16} color={c.selected} />
          <Text style={s.privateTitle}>Your private notes</Text>
        </View>
        <Text style={s.privateText}>{claim.item.privateDetails || 'None written down.'}</Text>
      </FadeIn>

      <FadeIn index={3} style={s.block}>
        <Eyebrow>Signals</Eyebrow>
        <Signal
          good={reported > 0}
          icon="bell"
          text={reported > 0 ? `Reported it lost before it was handed in (${reported} report${reported === 1 ? '' : 's'}).` : 'Did not report it lost before it was handed in.'}
        />
        {claim.earlierRejections > 0 ? (
          <Signal good={false} icon="error" text={`${claim.earlierRejections} earlier claim${claim.earlierRejections === 1 ? '' : 's'} of theirs were turned down.`} />
        ) : (
          <Signal good icon="shield" text="No earlier claims of theirs were turned down." />
        )}
      </FadeIn>

      {waiting ? (
        <Field label="Reason" hint="Needed to turn it down. The claimant will read it." value={reason} onChangeText={setReason} multiline />
      ) : null}
      {claim.decisionReason ? <Text style={s.reason}>Reason given: {claim.decisionReason}</Text> : null}
      <ErrorText message={error} />
    </Screen>
  );
}

function Signal({ good, icon, text }: { good: boolean; icon: IconName; text: string }) {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.signal}>
      <View style={[s.signalIcon, { backgroundColor: good ? c.successSoft : c.dangerSoft }]}>
        <Icon name={icon} size={15} color={good ? c.success : c.danger} />
      </View>
      <Text style={s.signalText}>{text}</Text>
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  pair: { flexDirection: 'row', gap: space.sm },
  itemRow: { flexDirection: 'row', alignItems: 'center', gap: space.md },
  thumb: { width: 64, height: 64, borderRadius: radius.card },
  itemName: { ...type.title3, color: c.text },
  itemMeta: { ...type.footnote, color: c.textSecondary },
  contested: { flexDirection: 'row', gap: space.sm, alignItems: 'center', padding: space.md, borderRadius: radius.card, backgroundColor: brand.pink },
  contestedText: { ...type.subhead, fontFamily: type.headline.fontFamily, color: brand.onPink, flex: 1 },
  block: { gap: space.sm },
  quote: { padding: space.lg, borderRadius: radius.tile, backgroundColor: c.field, gap: space.md },
  quoteText: { ...type.title3, fontFamily: type.body.fontFamily, color: c.text },
  quoteMeta: { ...type.subhead, color: c.textSecondary },
  who: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  avatar: { width: 32, height: 32, borderRadius: 16, backgroundColor: brand.navy, alignItems: 'center', justifyContent: 'center' },
  avatarText: { ...type.subhead, fontFamily: type.headline.fontFamily, color: brand.onNavy },
  whoName: { ...type.subhead, fontFamily: type.headline.fontFamily, color: c.text },
  whoMeta: { ...type.footnote, color: c.textSecondary },
  private: { gap: space.sm, padding: space.lg, borderRadius: radius.tile, borderWidth: 1.5, borderColor: c.selected, borderStyle: 'dashed' },
  privateHead: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  privateTitle: { ...type.headline, color: c.selected },
  privateText: { ...type.body, color: c.text },
  signal: { flexDirection: 'row', alignItems: 'center', gap: space.md },
  signalIcon: { width: 30, height: 30, borderRadius: 15, alignItems: 'center', justifyContent: 'center' },
  signalText: { ...type.subhead, color: c.text, flex: 1 },
  reason: { ...type.subhead, color: c.textSecondary },
}));
