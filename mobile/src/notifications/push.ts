// Lesson 18: ask permission, get this phone's push token, and give it to the server.
//
// A push token is like a postal address for this app on this phone. The server sends a message to
// Expo with the address; Expo hands it to Apple or Google; they deliver it to the phone.

import { Platform } from 'react-native';
import Constants from 'expo-constants';
import * as Device from 'expo-device';
import * as Notifications from 'expo-notifications';
import { api } from '@/api/client';

/** What to do with a notification that arrives while the app is open: show it anyway. */
Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowBanner: true,
    shouldShowList: true,
    shouldPlaySound: true,
    shouldSetBadge: false,
  }),
});

let myToken: string | null = null;

/**
 * Returns the token, or null if this phone can't get notifications (a simulator, Expo Go on
 * Android, or the person said no). The app works fine without them: emails still go.
 */
export async function registerForPush(): Promise<string | null> {
  if (Platform.OS === 'web' || !Device.isDevice) {
    return null; // simulators and emulators can't receive real notifications
  }
  try {
    if (Platform.OS === 'android') {
      // Android groups notifications into "channels" the person can switch off one by one.
      await Notifications.setNotificationChannelAsync('default', {
        name: 'FoundHive',
        importance: Notifications.AndroidImportance.DEFAULT,
      });
    }
    let { status } = await Notifications.getPermissionsAsync();
    if (status !== 'granted') {
      ({ status } = await Notifications.requestPermissionsAsync());
    }
    if (status !== 'granted') {
      return null;
    }
    // The EAS project id (lesson 18, step 1) tells Expo which app this token belongs to.
    const projectId = Constants.expoConfig?.extra?.eas?.projectId ?? Constants.easConfig?.projectId;
    const { data } = await Notifications.getExpoPushTokenAsync(projectId ? { projectId } : undefined);
    await api('/api/v1/me/push-tokens', { method: 'POST', body: { token: data } });
    myToken = data;
    return data;
  } catch (error) {
    console.warn('Push notifications are off on this phone:', error);
    return null;
  }
}

/** On signing out: stop sending this person's notifications to this phone. */
export async function forgetPush(): Promise<void> {
  if (!myToken) {
    return;
  }
  try {
    await api('/api/v1/me/push-tokens/remove', { method: 'POST', body: { token: myToken } });
  } catch {
    // Signing out must still work if the server can't be reached.
  }
  myToken = null;
}
