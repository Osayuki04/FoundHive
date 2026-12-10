// Lesson 18: when a notification is tapped, open the screen it is about.
// A component of its own so the layout can leave it out where notifications don't exist (the web).

import { useEffect } from 'react';
import { router } from 'expo-router';
import * as Notifications from 'expo-notifications';
import { screenFor } from '@/lib/notificationRoute';

export function NotificationTaps() {
  const tapped = Notifications.useLastNotificationResponse();
  useEffect(() => {
    if (!tapped) {
      return;
    }
    const path = screenFor(tapped.notification.request.content.data);
    if (path) {
      router.push(path as never);
    }
  }, [tapped]);
  return null;
}
