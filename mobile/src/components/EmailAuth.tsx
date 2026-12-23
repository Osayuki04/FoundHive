// Visitors' accounts. Two doors, one engine: "Create account" asks for a name and an email, "Log in"
// only the email. Both then send a 6-digit code (the server makes the account the first time). Google
// and Microsoft skip the code and bring the person's name and photo with them.

import { useState, type ComponentProps } from 'react';
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, TextInput, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { api, ApiError } from '@/api/client';
import type { TokenResponse } from '@/api/types';
import { setSession } from '@/auth/session';
import { CodeInput } from '@/components/CodeInput';
import { OAuthButtons } from '@/components/OAuthButtons';
import { Button, ErrorText, IconButton } from '@/components/ui';
import { nameFor, rememberName } from '@/lib/store';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

type Mode = 'signUp' | 'logIn';

export function EmailAuth({ mode }: { mode: Mode }) {
  const s = useStyles();
  const insets = useSafeAreaInsets();
  const { next } = useLocalSearchParams<{ next?: string }>();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [codeSent, setCodeSent] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const signUp = mode === 'signUp';

  async function run(step: () => Promise<void>) {
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      await step();
    } catch (e) {
      setError(e instanceof ApiError || e instanceof Error ? e.message : 'Something went wrong.');
      if (e instanceof ApiError) setFieldErrors(e.fieldErrors);
    } finally {
      setBusy(false);
    }
  }

  const sendCode = () =>
    run(async () => {
      await api('/api/v1/public/login-code', { method: 'POST', body: { email: email.trim() }, auth: false });
      setCode('');
      setCodeSent(true);
    });

  async function finish(tokens: TokenResponse, confirmedEmail: string, profile: { name: string | null; photo: string | null }) {
    await setSession({
      kind: 'claimant',
      email: confirmedEmail,
      name: profile.name,
      photo: profile.photo,
      accessToken: tokens.accessToken,
      refreshToken: tokens.refreshToken,
    });
    // This screen is a sheet: close it, then carry on to where they were going.
    router.dismiss();
    if (next && next !== '/me' && next !== '/account') {
      router.push(next as never);
    }
  }

  const verify = (typed = code) =>
    run(async () => {
      const tokens = await api<TokenResponse>('/api/v1/public/login', {
        method: 'POST',
        body: { email: email.trim(), code: typed.trim() },
        auth: false,
      });
      const typedName = name.trim();
      if (typedName) await rememberName(email.trim(), typedName);
      await finish(tokens, email.trim(), { name: typedName || (await nameFor(email.trim())), photo: null });
    });

  const other = () => router.replace(`${signUp ? '/sign-in' : '/sign-up'}${next ? `?next=${encodeURIComponent(next)}` : ''}` as never);
  const oauth = (
    <OAuthButtons
      as="CLAIMANT"
      verb={signUp ? 'Sign up with' : 'Continue with'}
      or={signUp ? 'below' : 'above'}
      onSignedIn={({ tokens, email: confirmed, name: given, photo }) => finish(tokens, confirmed, { name: given, photo })}
    />
  );

  return (
    <KeyboardAvoidingView style={s.screen} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <View style={[s.top, { paddingTop: Platform.OS === 'ios' ? space.lg : insets.top + space.sm }]}>
        <IconButton icon={codeSent ? 'back' : 'close'} label={codeSent ? 'Back' : 'Close'} onPress={() => (codeSent ? setCodeSent(false) : router.dismiss())} />
      </View>
      <ScrollView contentContainerStyle={s.inside} keyboardShouldPersistTaps="handled">
        {codeSent ? (
          <>
            <Text style={s.bigTitle} accessibilityRole="header">
              Enter the code
            </Text>
            <Text style={s.sub}>Sent to {email.trim()}</Text>
            <CodeInput
              label="6-digit code"
              value={code}
              onChange={setCode}
              length={6}
              digitsOnly
              keyboardType="number-pad"
              oneTimeCode
              autoFocus
              error={fieldErrors.code}
              onFilled={(typed) => !busy && verify(typed)}
            />
            <ErrorText message={error} />
            <Button label="Continue" onPress={() => verify()} busy={busy} disabled={code.trim().length !== 6} />
            <Button label="Resend code" kind="plain" onPress={sendCode} disabled={busy} />
          </>
        ) : signUp ? (
          <>
            <Text style={s.centerTitle} accessibilityRole="header">
              Create account
            </Text>
            <View style={s.stack}>
              {oauth}
              <BoxField label="Name" value={name} onChangeText={setName} autoComplete="name" textContentType="name" />
              <BoxField
                label="Email address"
                value={email}
                onChangeText={setEmail}
                keyboardType="email-address"
                autoCapitalize="none"
                autoComplete="email"
                textContentType="emailAddress"
                error={fieldErrors.email}
                onSubmitEditing={email.trim() ? sendCode : undefined}
              />
              <ErrorText message={error} />
              <Button label="Create account" onPress={sendCode} busy={busy} disabled={!email.trim() || !name.trim()} />
            </View>
          </>
        ) : (
          <>
            <Text style={s.bigTitle} accessibilityRole="header">
              What’s your email?
            </Text>
            <View style={s.stack}>
              <BoxField
                label="Email address"
                value={email}
                onChangeText={setEmail}
                keyboardType="email-address"
                autoCapitalize="none"
                autoComplete="email"
                textContentType="emailAddress"
                autoFocus
                error={fieldErrors.email}
                onSubmitEditing={email.trim() ? sendCode : undefined}
              />
              <ErrorText message={error} />
              <Button label="Continue" onPress={sendCode} busy={busy} disabled={!email.trim()} />
              {oauth}
            </View>
          </>
        )}
      </ScrollView>
      {codeSent ? null : (
        <Pressable accessibilityRole="button" onPress={other} style={[s.switch, { paddingBottom: Math.max(insets.bottom, space.lg) }]}>
          <Text style={s.switchText}>
            {signUp ? 'Have an account? ' : 'New here? '}
            <Text style={s.switchLink}>{signUp ? 'Log in' : 'Sign up'}</Text>
          </Text>
        </Pressable>
      )}
    </KeyboardAvoidingView>
  );
}

/** A text box with its label inside, above what's typed. */
function BoxField({ label, error, ...input }: ComponentProps<typeof TextInput> & { label: string; error?: string }) {
  const s = useStyles();
  const c = useColours();
  const [focused, setFocused] = useState(false);
  return (
    <View>
      <View style={[s.box, focused && s.boxFocused, error ? s.boxError : null]}>
        <Text style={s.boxLabel}>{label}</Text>
        <TextInput
          accessibilityLabel={label}
          style={s.boxInput}
          placeholderTextColor={c.textTertiary}
          returnKeyType="next"
          onFocus={() => setFocused(true)}
          onBlur={() => setFocused(false)}
          {...input}
        />
      </View>
      {error ? <Text style={s.boxErrorText}>{error}</Text> : null}
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  screen: { flex: 1, backgroundColor: c.background },
  top: { paddingHorizontal: space.lg, flexDirection: 'row' },
  inside: { padding: space.lg, paddingTop: space.xl, gap: space.lg },
  stack: { gap: space.md },
  centerTitle: { ...type.title2, color: c.text, textAlign: 'center', marginBottom: space.xxl },
  bigTitle: { ...type.title1, color: c.text },
  sub: { ...type.subhead, color: c.textSecondary, marginTop: -space.sm },
  box: {
    borderWidth: 1.5,
    borderColor: c.border,
    borderRadius: radius.card,
    paddingHorizontal: space.lg,
    paddingTop: space.sm,
    paddingBottom: space.xs,
    backgroundColor: c.card,
  },
  boxFocused: { borderColor: c.selected },
  boxError: { borderColor: c.danger },
  boxLabel: { ...type.caption, color: c.textTertiary },
  boxInput: { ...type.body, color: c.text, paddingVertical: space.xs, minHeight: 32 },
  boxErrorText: { ...type.footnote, color: c.danger, marginTop: space.xs },
  switch: { alignItems: 'center', paddingTop: space.md },
  switchText: { ...type.subhead, color: c.textSecondary },
  switchLink: { color: c.link, fontFamily: type.headline.fontFamily },
}));
