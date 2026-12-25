// Profile, after GroupMe's: your photo big in the middle, your name under it, then a short list of
// plain rows with an icon each. Guests get a grey face and the two ways in.

import { useState } from 'react';
import { Alert, Pressable, Share, Switch, Text, View } from 'react-native';
import Constants from 'expo-constants';
import { router } from 'expo-router';
import { api, ApiError } from '@/api/client';
import { useSession } from '@/auth/session';
import { signOut } from '@/auth/signOut';
import { Avatar, displayName } from '@/components/Avatar';
import { Icon, type IconName } from '@/components/Icon';
import { Button, ErrorText, FadeIn, Screen } from '@/components/ui';
import { forgetRecentBoxes, setOnboarded, useRecentBoxes } from '@/lib/store';
import { radius, setAppearance, space, type, useAppearance, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function Account() {
  const s = useStyles();
  const session = useSession();
  const recent = useRecentBoxes();
  const [error, setError] = useState<string | null>(null);

  async function doSignOut() {
    await signOut();
    router.replace('/');
  }

  // Everything we hold about this person, handed to the share sheet so they can keep it.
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
    Alert.alert('Delete your account?', 'Open claims are withdrawn and reports deleted. This can’t be undone.', [
      { text: 'Keep it', style: 'cancel' },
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
    ]);
  }

  return (
    <Screen topInset tab>
      <FadeIn style={s.head}>
        <Avatar session={session} size={112} />
        <Text style={s.name} accessibilityRole="header" numberOfLines={1}>
          {session ? displayName(session) : 'Guest'}
        </Text>
        {session ? (
          <Text style={s.email} numberOfLines={1}>
            {session.kind === 'staff' ? `Staff · ${session.institutionName}` : session.email}
          </Text>
        ) : null}
      </FadeIn>

      {!session ? (
        <FadeIn index={1} style={s.ways}>
          <Button label="Sign up" onPress={() => router.push('/sign-up?next=/account')} />
          <Button label="Log in" kind="secondary" onPress={() => router.push('/sign-in?next=/account')} />
        </FadeIn>
      ) : null}

      <ErrorText message={error} />

      <FadeIn index={2} style={s.rows}>
        {session?.kind === 'claimant' ? <Line icon="ticket" title="My claims" onPress={() => router.push('/me')} /> : null}
        {session?.kind === 'staff' ? <Line icon="staff" title="Staff desk" onPress={() => router.push('/staff')} /> : null}
        {!session ? <Line icon="staff" title="Staff sign in" onPress={() => router.push('/staff/sign-in')} /> : null}
        {!session ? <Line icon="building" title="Sign up your business" onPress={() => router.push('/business/sign-up')} /> : null}
        {session?.kind === 'claimant' ? <Line icon="download" title="Download my data" onPress={downloadMyData} /> : null}
        {recent.length > 0 ? <Line icon="history" title="Clear recent places" onPress={forgetRecentBoxes} /> : null}
        <DarkMode />
        <Line icon="info" title="Show intro" onPress={() => setOnboarded(false)} />
        {session ? <Line icon="signOut" title="Sign out" onPress={doSignOut} /> : null}
        {session?.kind === 'claimant' ? <Line icon="trash" title="Delete account" onPress={deleteAccount} danger /> : null}
      </FadeIn>

      <Text style={s.version}>FoundHive {Constants.expoConfig?.version ?? ''}</Text>
    </Screen>
  );
}

function Line({ icon, title, onPress, danger }: { icon: IconName; title: string; onPress: () => void; danger?: boolean }) {
  const s = useStyles();
  const c = useColours();
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={title} onPress={onPress} style={({ pressed }) => [s.line, pressed && s.pressed]}>
      <View style={s.lineIcon}>
        <Icon name={icon} size={17} color={danger ? c.danger : c.text} />
      </View>
      <Text style={[s.lineTitle, danger && { color: c.danger }]}>{title}</Text>
    </Pressable>
  );
}

/** The light/dark switch. Light unless you turn this on; the app remembers your choice. */
function DarkMode() {
  const s = useStyles();
  const c = useColours();
  const dark = useAppearance() === 'dark';
  return (
    <View style={s.line}>
      <View style={s.lineIcon}>
        <Icon name="moon" size={17} color={c.text} />
      </View>
      <Text style={[s.lineTitle, s.grow]}>Dark mode</Text>
      <Switch
        accessibilityLabel="Dark mode"
        value={dark}
        onValueChange={(on) => setAppearance(on ? 'dark' : 'light')}
        trackColor={{ true: c.primary, false: c.border }}
        thumbColor="#FFFFFF"
        ios_backgroundColor={c.border}
      />
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  head: { alignItems: 'center', gap: space.xs, paddingTop: space.xxl, paddingBottom: space.md },
  name: { ...type.title1, color: c.text, marginTop: space.md },
  email: { ...type.subhead, color: c.textSecondary },
  ways: { gap: space.sm },
  rows: { gap: space.xxs },
  line: { flexDirection: 'row', alignItems: 'center', gap: space.lg, paddingVertical: space.md, borderRadius: radius.card },
  pressed: { opacity: 0.6 },
  lineIcon: { width: 36, height: 36, borderRadius: radius.sm, backgroundColor: c.field, alignItems: 'center', justifyContent: 'center' },
  lineTitle: { ...type.callout, fontFamily: type.headline.fontFamily, color: c.text },
  grow: { flex: 1 },
  version: { ...type.footnote, color: c.textTertiary, textAlign: 'center', marginTop: space.lg },
}));
