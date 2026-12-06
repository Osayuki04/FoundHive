// Lesson 16: everything this person has asked for: claims (with the pickup code) and lost reports.

import { useCallback, useState } from 'react';
import { Alert, Share, StyleSheet, Text } from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { LostReport, MyClaim, PickupCode } from '@/api/types';
import { NeedsSignIn } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { signOut } from '@/auth/signOut';
import { Body, Button, Card, ErrorText, Pill, Screen, Title, colours } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';

export default function MeScreen() {
  return (
    <NeedsSignIn>
      <Me />
    </NeedsSignIn>
  );
}

function Me() {
  const session = useSession();
  const [claims, setClaims] = useState<MyClaim[]>([]);
  const [reports, setReports] = useState<LostReport[]>([]);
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

  // Runs every time this screen comes into view, so it's fresh after sending a claim.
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

  // Lesson 21: everything we hold about this person, handed to the phone's share sheet so they can
  // save it or email it to themselves.
  async function downloadMyData() {
    try {
      const data = await api<object>('/api/v1/public/me/data');
      await Share.share({ title: 'My FoundHive data', message: JSON.stringify(data, null, 2) });
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    }
  }

  function deleteAccount() {
    Alert.alert(
      'Delete your account?',
      'Your open claims are withdrawn, your reports deleted and your email forgotten. This cannot be undone.',
      [
        { text: 'Keep my account', style: 'cancel' },
        {
          text: 'Delete',
          style: 'destructive',
          onPress: async () => {
            try {
              await api('/api/v1/public/me', { method: 'DELETE' });
              await signOut();
              router.replace('/');
            } catch (e) {
              setError(e instanceof ApiError ? e.message : 'Something went wrong.');
            }
          },
        },
      ],
    );
  }

  return (
    <Screen>
      <Body muted>Signed in as {session?.email}</Body>
      <ErrorText message={error} />

      <Title>My claims</Title>
      {claims.length === 0 ? <Body muted>None yet.</Body> : null}
      {claims.map((claim) => (
        <Card key={claim.id}>
          <Text style={styles.name}>{claim.itemName}</Text>
          <Body muted>{claim.institutionName}</Body>
          <Pill text={nice(claim.status)} tone={claim.status === 'APPROVED' ? 'good' : claim.status === 'REJECTED' ? 'danger' : 'brand'} />
          {claim.status === 'APPROVED' && claim.pickupBy ? <Body>Collect it by {formatDate(claim.pickupBy)}. Bring photo ID.</Body> : null}
          {claim.decisionReason ? <Body muted>{claim.decisionReason}</Body> : null}
          {codes[claim.id] ? (
            <>
              <Body>Show this code at the desk:</Body>
              <Text style={styles.code} selectable>
                {codes[claim.id].code}
              </Text>
            </>
          ) : null}
          {claim.status === 'APPROVED' ? <Button label="Show my pickup code" onPress={() => showPickupCode(claim)} /> : null}
          {claim.status === 'SUBMITTED' || claim.status === 'APPROVED' ? (
            <Button label="Withdraw" kind="secondary" onPress={() => withdraw(claim)} />
          ) : null}
        </Card>
      ))}

      <Title>Things I lost</Title>
      {reports.length === 0 ? <Body muted>None yet.</Body> : null}
      {reports.map((report) => (
        <Card key={report.id}>
          <Text style={styles.name}>{nice(report.category)}</Text>
          <Body>{report.description}</Body>
          <Body muted>Lost {formatDate(report.dateLost)}</Body>
          <Pill text={nice(report.status)} />
          {report.status === 'OPEN' ? <Button label="I found it, close this" kind="secondary" onPress={() => closeReport(report)} /> : null}
        </Card>
      ))}

      <Button
        label="Sign out"
        kind="secondary"
        onPress={async () => {
          await signOut();
          router.replace('/');
        }}
      />

      <Title>Your data</Title>
      <Button label="Download my data" kind="secondary" onPress={downloadMyData} />
      <Button label="Delete my account" kind="danger" onPress={deleteAccount} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  name: { fontSize: 17, fontWeight: '600', color: colours.text },
  code: { fontSize: 32, fontWeight: '700', letterSpacing: 4, textAlign: 'center', color: colours.text, paddingVertical: 8 },
});
