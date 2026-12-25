// A business joins FoundHive: its name, the owner's account, then "check your email".
// The owner can sign in once they've opened the link in that email (SignupService.java).

import { useState } from 'react';
import { Text, View } from 'react-native';
import { Image } from 'expo-image';
import { router } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { Message, SignupResult } from '@/api/types';
import { Button, ErrorText, FadeIn, Field, Note, Screen } from '@/components/ui';
import { images } from '@/lib/images';
import { brand, radius, space, type } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

/** "Bean & Leaf Café" → "bean-leaf-cafe": lowercase letters, numbers and single dashes. */
function toSlug(name: string): string {
  return name
    .normalize('NFKD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 60);
}

export default function BusinessSignUp() {
  const s = useStyles();
  const [business, setBusiness] = useState('');
  const [slug, setSlug] = useState('');
  const [slugTouched, setSlugTouched] = useState(false);
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [done, setDone] = useState<SignupResult | null>(null);
  const [resent, setResent] = useState(false);

  const shortName = slugTouched ? slug : toSlug(business);
  const ready = business.trim() && shortName.length >= 3 && name.trim() && email.trim() && password.length >= 12;

  async function signUp() {
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      const result = await api<SignupResult>('/api/v1/signup', {
        method: 'POST',
        auth: false,
        body: { institutionName: business.trim(), slug: shortName, yourName: name.trim(), email: email.trim(), password },
      });
      setDone(result);
    } catch (e) {
      if (e instanceof ApiError) {
        setFieldErrors(e.fieldErrors);
        setError(Object.keys(e.fieldErrors).length ? null : e.message);
      } else {
        setError('Something went wrong.');
      }
    } finally {
      setBusy(false);
    }
  }

  async function resend() {
    setBusy(true);
    try {
      await api<Message>('/api/v1/auth/resend-verification', { method: 'POST', auth: false, body: { email: email.trim() } });
      setResent(true);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  }

  if (done) {
    return (
      <Screen>
        <FadeIn style={s.head}>
          <Text style={s.title} accessibilityRole="header">
            Check your email
          </Text>
          <Text style={s.lede}>We sent a link to {done.email}. Open it, then sign in.</Text>
        </FadeIn>
        <Note icon="qr" title={done.institution.name}>
          Your box code is {done.institution.publicCode}. Once you sign in, print your QR poster from Settings.
        </Note>
        <ErrorText message={error} />
        <Button label="Go to sign in" icon="arrow" onPress={() => router.replace('/staff/sign-in')} />
        <Button label={resent ? 'Sent again' : 'Send the link again'} kind="plain" busy={busy} disabled={resent} onPress={resend} />
      </Screen>
    );
  }

  return (
    <Screen>
      <FadeIn style={s.banner}>
        <Image source={images.desk} style={s.bannerPhoto} contentFit="cover" accessible={false} />
        <View style={s.bannerTag}>
          <Text style={s.bannerTagText}>FOR BUSINESSES</Text>
        </View>
      </FadeIn>
      <View style={s.head}>
        <Text style={s.title} accessibilityRole="header">
          Sign up your business
        </Text>
      </View>
      <Field label="Business name" value={business} onChangeText={setBusiness} placeholder="Bean & Leaf Café" error={fieldErrors.institutionName} returnKeyType="next" />
      <Field
        label="Short name"
        hint="Used in links. Letters, numbers and dashes."
        value={shortName}
        onChangeText={(value) => {
          setSlugTouched(true);
          setSlug(value.toLowerCase());
        }}
        autoCapitalize="none"
        autoCorrect={false}
        placeholder="bean-leaf-cafe"
        error={fieldErrors.slug}
      />
      <Field label="Your name" value={name} onChangeText={setName} autoComplete="name" textContentType="name" error={fieldErrors.yourName} returnKeyType="next" />
      <Field
        label="Email"
        value={email}
        onChangeText={setEmail}
        keyboardType="email-address"
        autoCapitalize="none"
        autoComplete="email"
        textContentType="username"
        placeholder="you@business.com"
        error={fieldErrors.email}
      />
      <Field
        label="Password"
        hint="At least 12 characters."
        value={password}
        onChangeText={setPassword}
        secureTextEntry
        revealable
        autoComplete="new-password"
        textContentType="newPassword"
        error={fieldErrors.password}
        returnKeyType="go"
        onSubmitEditing={() => (ready ? signUp() : undefined)}
      />
      <ErrorText message={error} />
      <Button label="Create account" onPress={signUp} busy={busy} disabled={!ready} />
      <Button label="I already have an account" kind="plain" onPress={() => router.replace('/staff/sign-in')} />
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
  lede: { ...type.body, color: c.textSecondary },
}));
