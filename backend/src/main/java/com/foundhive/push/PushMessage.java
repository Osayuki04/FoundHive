package com.foundhive.push;

import java.util.Map;

/**
 * Lesson 18: one notification for one phone.
 *
 * @param to    the phone's Expo push token
 * @param title the bold first line
 * @param body  the text under it
 * @param data  hidden extras the app reads when the notification is tapped, like which screen to open
 */
public record PushMessage(String to, String title, String body, Map<String, String> data) {
}
