// The person's face: the photo Google shared, or the first letter of their name on pink.
// Navy for staff, so it's clear which hat they're wearing. A grey person when nobody's signed in.

import { Text, View } from 'react-native';
import { Image } from 'expo-image';
import type { Session } from '@/auth/session';
import { brand, fonts, useColours } from '@/theme';
import { Icon } from './Icon';

export function displayName(session: Session): string {
  return session.name?.trim() || session.email.split('@')[0];
}

export function Avatar({ session, size }: { session: Session | null; size: number }) {
  const c = useColours();
  const round = { width: size, height: size, borderRadius: size / 2 };
  if (!session) {
    return (
      <View style={[round, { backgroundColor: c.field, alignItems: 'center', justifyContent: 'center' }]}>
        <Icon name="person" size={size * 0.45} color={c.textTertiary} />
      </View>
    );
  }
  if (session.photo) {
    return <Image source={{ uri: session.photo }} style={[round, { backgroundColor: c.field }]} contentFit="cover" transition={150} accessible={false} />;
  }
  const staff = session.kind === 'staff';
  return (
    <View style={[round, { backgroundColor: staff ? brand.navy : brand.pink, alignItems: 'center', justifyContent: 'center' }]}>
      <Text style={{ fontFamily: fonts.display, fontSize: size * 0.42, color: staff ? brand.onNavy : brand.onPink }}>
        {displayName(session).charAt(0).toUpperCase()}
      </Text>
    </View>
  );
}
