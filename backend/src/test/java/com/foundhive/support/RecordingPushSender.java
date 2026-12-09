package com.foundhive.support;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import com.foundhive.push.PushMessage;
import com.foundhive.push.PushSender;

/**
 * Lesson 18: a pretend Expo for the tests, like {@link RecordingEmailSender} is a pretend mail server.
 * It remembers every notification, and a test can say "this phone is gone" to see it cleaned up.
 */
public class RecordingPushSender implements PushSender {

    private final List<PushMessage> sent = new CopyOnWriteArrayList<>();
    private final Set<String> uninstalled = ConcurrentHashMap.newKeySet();

    @Override
    public List<String> send(List<PushMessage> messages) {
        sent.addAll(messages);
        return messages.stream().map(PushMessage::to).filter(uninstalled::contains).toList();
    }

    public List<PushMessage> sentTo(String token) {
        return sent.stream().filter(message -> message.to().equals(token)).toList();
    }

    /** Pretend the app was deleted from this phone: Expo would answer DeviceNotRegistered. */
    public void uninstall(String token) {
        uninstalled.add(token);
    }
}
