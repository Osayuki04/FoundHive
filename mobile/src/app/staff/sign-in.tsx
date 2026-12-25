// Staff sign in with the email and password their institution's owner invited them with, the same as
// the API. Or with Google or Microsoft, if their account's email matches.

import { useState } from 'react';
import { Text, View } from 'react-native';
import { Image } from 'expo-image';
import { router } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { Me, TokenResponse } from '@/api/types';
import { setSession } from '@/auth/session';
import { OAuthButtons } from '@/components/OAuthButtons';
import { Button, ErrorText, FadeIn, Field, OrDivider, Screen } from '@/components/ui';
import { images } from '@/lib/images';
import { brand, radius, space, type } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function StaffSignIn() {
  const s = useStyles();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function finish(tokens: TokenResponse, profile: { name?: string | null; photo?: string | null } = {}) {
    // Which institution? The token knows; /auth/me tells us its name and slug.
    const me = await api<Me>('/api/v1/auth/me', { bearer: tokens.accessToken });
    await setSession({
      kind: 'staff',
      email: me.email,
      slug: me.institution.slug,
      institutionName: me.institution.name,
      name: profile.name ?? me.displayName,
      photo: profile.photo ?? null,
      accessToken: tokens.accessToken,
      refreshToken: tokens.refreshToken,
    });
    router.dismiss();
    router.push('/staff');
  }

  async function signIn() {
    setBusy(true);
    setError(null);
    try {
      const tokens = await api<TokenResponse>('/api/v1/auth/login', {
        method: 'POST',
        body: { email: email.trim(), password },
        auth: false,
      });
      await finish(tokens);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Screen>
      <FadeIn style={s.banner}>
        <Image source={images.shelf} style={s.bannerPhoto} contentFit="cover" accessible={false} />
        <View style={s.bannerTag}>
          <Text style={s.bannerTagText}>FOR STAFF</Text>
        </View>
      </FadeIn>
      <View style={s.head}>
        <Text style={s.title} accessibilityRole="header">
          Staff sign in
        </Text>
      </View>
      <Field
        label="Work email"
        value={email}
        onChangeText={setEmail}
        keyboardType="email-address"
        autoCapitalize="none"
        autoComplete="email"
        textContentType="username"
        placeholder="you@institution.org"
        returnKeyType="next"
      />
      <Field
        label="Password"
        value={password}
        onChangeText={setPassword}
        secureTextEntry
        revealable
        autoComplete="password"
        textContentType="password"
        returnKeyType="go"
        onSubmitEditing={signIn}
      />
      <ErrorText message={error} />
      <Button label="Sign in" onPress={signIn} busy={busy} disabled={!email.trim() || !password} />
      <OAuthButtons as="STAFF" onSignedIn={({ tokens, name, photo }) => finish(tokens, { name, photo })} />
      <OrDivider label="new here?" />
      <Button label="Sign up your business" kind="soft" icon="building" onPress={() => router.replace('/business/sign-up')} />
      <Button label="I have an invitation" kind="plain" icon="mail" onPress={() => router.replace('/staff/join')} />
    </Screen>
  );
}

const useStyles = makeStyles((c) => ({
  banner: { borderRadius: radius.tile, overflow: 'hidden', backgroundColor: brand.navy },
  bannerPhoto: { width: '100%', height: 150 },
  bannerTag: {
    position: 'absolute',
    left: space.md,
    bottom: space.md,
    paddingHorizontal: space.md,
    paddingVertical: 6,
    borderRadius: radius.full,
    backgroundColor: brand.navy,
  },
  bannerTagText: { ...type.eyebrow, color: brand.onNavy },
  head: { gap: space.sm },
  title: { ...type.title1, color: c.text },
}));
