package com.foundhive.push;

import java.util.List;

/**
 * Lesson 18: sends notifications to phones. Like {@code EmailSender}: the rest of the app only knows
 * this interface, and tests swap in a pretend one.
 */
public interface PushSender {

    /**
     * @return the tokens the push service says are dead (the app was deleted, or notifications were
     *         turned off for good). We forget those.
     */
    List<String> send(List<PushMessage> messages);
}
