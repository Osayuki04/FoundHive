// Account: who is signed in, staff mode, your data (lesson 21) and app settings.

import { useState } from 'react';
import { Alert, Share } from 'react-native';
import Constants from 'expo-constants';
import { router } from 'expo-router';
import { api, API_URL, ApiError } from '@/api/client';
import { useSession } from '@/auth/session';
import { signOut } from '@/auth/signOut';
import { ErrorText, LargeTitle, Row, Screen, Section } from '@/components/ui';
import { forgetRecentBoxes, setOnboarded, useRecentBoxes } from '@/lib/store';
import { useColours } from '@/theme';

export default function Account() {
  const c = useColours();
  const session = useSession();
  const recent = useRecentBoxes();
  const [error, setError] = useState<string | null>(null);

  async function doSignOut() {
    await signOut();
    router.replace('/');
  }

  // Lesson 21: everything we hold about this person, handed to the share sheet so they can keep it.
  async function downloadMyData() {
    setError(null);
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
              await doSignOut();
            } catch (e) {
              setError(e instanceof ApiError ? e.message : 'Something went wrong.');
            }
          },
        },
      ],
    );
  }

  return (
    <Screen grouped topInset>
      <LargeTitle title="Account" />
      <ErrorText message={error} />

      {session?.kind === 'claimant' ? (
        <Section title="Signed in">
          <Row icon="mail" title={session.email} subtitle="Claims and reports are saved to this email" />
          <Row icon="signOut" title="Sign out" onPress={doSignOut} noChevron destructive />
        </Section>
      ) : session?.kind === 'staff' ? (
        <Section title="Staff">
          <Row icon="staff" iconTint={c.primary} title={session.institutionName} subtitle={session.email} onPress={() => router.push('/staff')} />
          <Row icon="signOut" title="Sign out" onPress={doSignOut} noChevron destructive />
        </Section>
      ) : (
        <Section title="Account" footer="Members of the public sign in with a 6-digit code sent to their email.">
          <Row icon="mail" title="Sign in with email" onPress={() => router.push('/sign-in?next=/account')} />
          <Row icon="staff" iconTint={c.primary} title="Staff sign in" onPress={() => router.push('/staff/sign-in')} />
        </Section>
      )}

      {session?.kind === 'claimant' ? (
        <Section title="Your data" footer="Deleting your account withdraws open claims and removes your reports.">
          <Row icon="download" title="Download my data" onPress={downloadMyData} noChevron />
          <Row icon="trash" title="Delete my account" onPress={deleteAccount} noChevron destructive />
        </Section>
      ) : null}

      <Section title="App">
        <Row icon="info" title="Show the introduction again" onPress={() => setOnboarded(false)} noChevron />
        {recent.length > 0 ? <Row icon="history" title="Clear recently opened boxes" onPress={forgetRecentBoxes} noChevron /> : null}
      </Section>

      <Section title="About">
        <Row title="Version" value={Constants.expoConfig?.version ?? '—'} />
        <Row title="Server" value={API_URL.replace(/^https?:\/\//, '')} />
      </Section>
    </Screen>
  );
}
