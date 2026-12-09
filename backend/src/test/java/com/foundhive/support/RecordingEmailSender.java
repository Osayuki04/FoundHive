package com.foundhive.support;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.foundhive.email.EmailSender;

/**
 * A pretend mail server for the tests: it doesn't send anything, it just remembers every email so a
 * test can read it, like you read Mailpit.
 */
public class RecordingEmailSender implements EmailSender {

    public record SentEmail(String to, String subject, String body) {
    }

    private static final Pattern LINK_TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final Pattern CODE_LINE = Pattern.compile("code is:\\s+([A-Za-z0-9_-]{20,})");

    private static final Pattern LOGIN_CODE = Pattern.compile("Your FoundHive code is: (\\d{6})");

    private final List<SentEmail> sent = new CopyOnWriteArrayList<>();

    @Override
    public void send(String to, String subject, String body) {
        sent.add(new SentEmail(to, subject, body));
    }

    public List<SentEmail> sentTo(String to) {
        return sent.stream().filter(email -> email.to().equals(to)).toList();
    }

    /** The newest email to this address. Fails the test if there isn't one. */
    public SentEmail lastTo(String to) {
        List<SentEmail> emails = sentTo(to);
        if (emails.isEmpty()) {
            throw new AssertionError("No email was sent to " + to);
        }
        return emails.getLast();
    }

    /** The code from the newest "confirm your email" link sent to this address. */
    public String verificationTokenFor(String to) {
        return find(LINK_TOKEN, lastTo(to).body());
    }

    /** The code from the newest invitation sent to this address. */
    public String invitationTokenFor(String to) {
        return find(CODE_LINE, lastTo(to).body());
    }

    /** Lesson 11: the newest 6-digit login code sent to this address. */
    public String loginCodeFor(String to) {
        return find(LOGIN_CODE, lastTo(to).body());
    }

    private static String find(Pattern pattern, String body) {
        Matcher matcher = pattern.matcher(body);
        if (!matcher.find()) {
            throw new AssertionError("No code found in this email:\n" + body);
        }
        return matcher.group(1);
    }
}
