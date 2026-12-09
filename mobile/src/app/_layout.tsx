// Lesson 14: the frame around every screen. Expo Router looks in src/app: every file there is a
// screen, and its path is the file's path. _layout.tsx is not a screen: it's what wraps them all.
//
// First launch shows the onboarding screens. Stack.Protected keeps the rest of the app out of
// reach until they are done, and keeps onboarding out of reach afterwards.

import { useEffect, useState } from 'react';
import { Platform } from 'react-native';
import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import {
  Inter_400Regular,
  Inter_500Medium,
  Inter_600SemiBold,
  Inter_700Bold,
  useFonts,
} from '@expo-google-fonts/inter';
import { Loading } from '@/components/ui';
import { loadSession, useSession } from '@/auth/session';
import { loadStore, useOnboarded } from '@/lib/store';
import { NotificationTaps } from '@/notifications/NotificationTaps';
import { registerForPush } from '@/notifications/push';
import { fonts, useColours } from '@/theme';

export default function RootLayout() {
  const c = useColours();
  const [fontsLoaded, fontError] = useFonts({ Inter_400Regular, Inter_500Medium, Inter_600SemiBold, Inter_700Bold });
  const [ready, setReady] = useState(false);
  const session = useSession();
  const onboarded = useOnboarded();
  const signedInAs = session ? `${session.kind}:${session.email}` : null;

  // Once, when the app opens: read the saved sign-in and settings from SecureStore.
  useEffect(() => {
    Promise.all([loadSession(), loadStore()]).finally(() => setReady(true));
  }, []);

  // Lesson 18: whenever someone signs in, make sure the server knows this phone's address.
  useEffect(() => {
    if (signedInAs) {
      registerForPush();
    }
  }, [signedInAs]);

  if (!ready || (!fontsLoaded && !fontError)) {
    return <Loading />;
  }
  return (
    <>
      <StatusBar style={c.scheme === 'dark' ? 'light' : 'dark'} />
      {Platform.OS !== 'web' ? <NotificationTaps /> : null}
      <Stack
        screenOptions={{
          headerTintColor: c.primary,
          headerStyle: { backgroundColor: c.background },
          headerTitleStyle: { fontFamily: fonts.semibold, color: c.text },
          headerLargeTitleStyle: { fontFamily: fonts.bold, color: c.text },
          headerShadowVisible: false,
          headerBackTitle: 'Back',
          contentStyle: { backgroundColor: c.background },
        }}
      >
        <Stack.Protected guard={!onboarded}>
          <Stack.Screen name="onboarding" options={{ headerShown: false, gestureEnabled: false }} />
        </Stack.Protected>
        <Stack.Protected guard={onboarded}>
          <Stack.Screen name="(tabs)" options={{ headerShown: false, title: 'Home' }} />
          <Stack.Screen name="enter-code" options={{ presentation: 'modal', title: 'Enter a box code' }} />
          <Stack.Screen name="sign-in" options={{ presentation: 'modal', title: 'Sign in' }} />
          <Stack.Screen name="box/[code]/index" options={{ title: 'Lost property' }} />
          <Stack.Screen name="box/[code]/item/[id]" options={{ title: 'Item' }} />
          <Stack.Screen name="box/[code]/claim/[itemId]" options={{ title: 'This is mine' }} />
          <Stack.Screen name="box/[code]/report" options={{ title: 'Report something lost' }} />
          <Stack.Screen name="staff/sign-in" options={{ presentation: 'modal', title: 'Staff sign in' }} />
          <Stack.Screen name="staff/index" options={{ title: 'Staff desk' }} />
          <Stack.Screen name="staff/add-item" options={{ title: 'Add a found item' }} />
          <Stack.Screen name="staff/item/[id]" options={{ title: 'Item' }} />
          <Stack.Screen name="staff/claims/index" options={{ title: 'Claims' }} />
          <Stack.Screen name="staff/claims/[id]" options={{ title: 'Claim' }} />
          <Stack.Screen name="staff/pickup" options={{ title: 'Hand over an item' }} />
        </Stack.Protected>
      </Stack>
    </>
  );
}
