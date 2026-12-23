// Type the 10-character code printed under a poster's QR code. We check it with the server first, so
// a typo gets a clear message here instead of an empty box.

import { useState } from 'react';
import { Text, View } from 'react-native';
import { Image } from 'expo-image';
import { router } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { PublicBox } from '@/api/types';
import { Button, Field, Screen } from '@/components/ui';
import { boxCodeFrom } from '@/lib/boxCode';
import { images } from '@/lib/images';
import { radius, space, type } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function EnterCode() {
  const s = useStyles();
  const [typed, setTyped] = useState('');
  const [error, setError] = useState<string | undefined>();
  const [busy, setBusy] = useState(false);

  async function open() {
    const code = boxCodeFrom(typed);
    if (!code) {
      setError('10 letters and numbers. Capitals matter.');
      return;
    }
    setBusy(true);
    setError(undefined);
    try {
      await api<PublicBox>(`/api/v1/public/boxes/${code}`, { auth: false });
      router.dismiss();
      router.push(`/box/${code}`);
    } catch (e) {
      setError(e instanceof ApiError && e.status === 404 ? 'No box has that code.' : (e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <Screen
      footer={
        <>
          <Button label="Open box" onPress={open} busy={busy} disabled={!typed.trim()} />
          <Button label="Search by name" kind="plain" onPress={() => { router.dismiss(); router.push('/institutions'); }} />
        </>
      }
    >
      <View style={s.where}>
        <Image source={images.poster} style={s.photo} contentFit="cover" accessible={false} />
        <Text style={s.whereText}>Under the QR code on the poster</Text>
      </View>
      <Field
        label="Box code"
        value={typed}
        onChangeText={(text) => {
          setTyped(text);
          setError(undefined);
        }}
        autoCapitalize="none"
        autoCorrect={false}
        autoFocus
        placeholder="k7Qm2xT9pa"
        maxLength={60}
        returnKeyType="go"
        onSubmitEditing={open}
        error={error}
        style={s.input}
      />
    </Screen>
  );
}

const useStyles = makeStyles((c) => ({
  where: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md, borderRadius: radius.md, backgroundColor: c.accentSoft },
  photo: { width: 56, height: 70, borderRadius: radius.sm },
  whereText: { ...type.subhead, color: c.textSecondary, flex: 1 },
  input: { ...type.title3, letterSpacing: 1.5, fontVariant: ['tabular-nums'] },
}));
