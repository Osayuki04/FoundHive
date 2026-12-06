// Lesson 14: the frame around every screen. Expo Router looks in src/app: every file there is a
// screen, and its path is the file's path (src/app/scan.tsx is the screen "/scan"), like PHP pages
// on a web server. _layout.tsx is not a screen: it's what wraps them all, like a PHP header include.

import { useEffect, useState } from 'react';
import { Platform } from 'react-native';
import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Loading } from '@/components/ui';
import { loadSession, useSession } from '@/auth/session';
import { NotificationTaps } from '@/notifications/NotificationTaps';
import { registerForPush } from '@/notifications/push';

export default function RootLayout() {
  const [ready, setReady] = useState(false);
  const session = useSession();

  // Once, when the app opens: read the saved sign-in from SecureStore.
  useEffect(() => {
    loadSession().finally(() => setReady(true));
  }, []);

  // Lesson 18: whenever someone is signed in, make sure the server knows this phone's address.
  useEffect(() => {
    if (session) {
      registerForPush();
    }
  }, [session?.kind, session?.email]);

  if (!ready) {
    return <Loading />;
  }
  return (
    <>
      <StatusBar style="dark" />
      {Platform.OS !== 'web' ? <NotificationTaps /> : null}
      <Stack screenOptions={{ headerTintColor: '#1F6FEB', headerBackTitle: 'Back' }}>
        <Stack.Screen name="index" options={{ title: 'FoundHive' }} />
        <Stack.Screen name="scan" options={{ title: 'Scan a QR code' }} />
        <Stack.Screen name="sign-in" options={{ title: 'Sign in' }} />
        <Stack.Screen name="me" options={{ title: 'My claims and reports' }} />
        <Stack.Screen name="box/[code]/index" options={{ title: 'Lost property' }} />
        <Stack.Screen name="box/[code]/item/[id]" options={{ title: 'Item' }} />
        <Stack.Screen name="box/[code]/claim/[itemId]" options={{ title: 'This is mine' }} />
        <Stack.Screen name="box/[code]/report" options={{ title: 'Report something lost' }} />
        <Stack.Screen name="staff/sign-in" options={{ title: 'Staff sign in' }} />
        <Stack.Screen name="staff/index" options={{ title: 'Items' }} />
        <Stack.Screen name="staff/add-item" options={{ title: 'Add a found item' }} />
        <Stack.Screen name="staff/item/[id]" options={{ title: 'Item' }} />
        <Stack.Screen name="staff/claims/index" options={{ title: 'Claims' }} />
        <Stack.Screen name="staff/claims/[id]" options={{ title: 'Claim' }} />
        <Stack.Screen name="staff/pickup" options={{ title: 'Hand over an item' }} />
      </Stack>
    </>
  );
}
