// Lesson 17: deciding a claim. The claimant's words on top, the private notebook underneath, so
// staff can compare them. Approving needs nothing else; rejecting needs a reason they will read.

import { useCallback, useState } from 'react';
import { Alert } from 'react-native';
import { router, useFocusEffect, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ClaimDetail } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Body, Button, Card, ErrorText, Field, Heading, Loading, Pill, Screen, Title } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';

export default function ClaimDetailScreen() {
  return (
    <NeedsStaff>
      <ClaimReview />
    </NeedsStaff>
  );
}

function ClaimReview() {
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
    Alert.alert('Turn this claim down?', `${claim?.fullName} will be told: "${reason.trim()}"`, [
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
  return (
    <Screen grouped>
      <Title>{claim.item.name}</Title>
      <Pill text={nice(claim.status)} tone="brand" />
      {claim.otherOpenClaims > 0 ? (
        <Pill text={`${claim.otherOpenClaims} other claim(s) for this item`} tone="danger" />
      ) : null}

      <Card>
        <Heading>What they say</Heading>
        <Body muted>
          {claim.fullName} · {claim.claimantEmail}
          {claim.phone ? ` · ${claim.phone}` : ''}
        </Body>
        <Body>“{claim.description}”</Body>
        {claim.whereLost ? <Body muted>Lost at: {claim.whereLost}</Body> : null}
      </Card>

      <Card>
        <Heading>Our private notes</Heading>
        <Body>{claim.item.privateDetails || 'None written down.'}</Body>
        <Body muted>Found {formatDate(claim.item.dateFound)}</Body>
      </Card>

      <Body muted>
        {claim.reportsBeforeItWasFound.length > 0
          ? `They reported it lost before it was handed in (${claim.reportsBeforeItWasFound.length} report).`
          : 'They did not report it lost before it was handed in.'}
        {claim.earlierRejections > 0 ? ` ${claim.earlierRejections} earlier claim(s) of theirs were turned down.` : ''}
      </Body>

      {claim.status === 'SUBMITTED' ? (
        <>
          <Button label="Approve" icon="check" busy={busy} onPress={() => decide('approve')} />
          <Field label="Reason (needed to turn it down)" value={reason} onChangeText={setReason} multiline />
          <Button label="Turn down" kind="danger" busy={busy} onPress={confirmReject} />
        </>
      ) : null}
      {claim.decisionReason ? <Body muted>Reason given: {claim.decisionReason}</Body> : null}
      <ErrorText message={error} />
    </Screen>
  );
}
