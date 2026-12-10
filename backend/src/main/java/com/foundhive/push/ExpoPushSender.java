package com.foundhive.push;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.foundhive.config.PushProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Lesson 18: sends notifications through Expo's push service, which passes them on to Apple (iPhones)
 * and Google (Android). One web request, and Expo deals with both.
 *
 * <p>Expo answers with one "ticket" per message, in the same order. A ticket with the error
 * {@code DeviceNotRegistered} means that phone will never accept notifications again.
 */
@Component
public class ExpoPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(ExpoPushSender.class);

    /** Expo accepts at most 100 messages per request. */
    private static final int BATCH = 100;

    private final PushProperties properties;
    private final RestClient http;

    public ExpoPushSender(PushProperties properties) {
        this.properties = properties;
        this.http = RestClient.builder().baseUrl(properties.url()).build();
    }

    @Override
    public List<String> send(List<PushMessage> messages) {
        List<String> dead = new ArrayList<>();
        if (!properties.enabled() || messages.isEmpty()) {
            return dead;
        }
        for (int start = 0; start < messages.size(); start += BATCH) {
            List<PushMessage> batch = messages.subList(start, Math.min(start + BATCH, messages.size()));
            dead.addAll(sendBatch(batch));
        }
        return dead;
    }

    private List<String> sendBatch(List<PushMessage> batch) {
        List<Map<String, Object>> body = batch.stream()
                .map(message -> Map.<String, Object>of(
                        "to", message.to(),
                        "title", message.title(),
                        "body", message.body(),
                        "data", message.data(),
                        "sound", "default"))
                .toList();
        try {
            ExpoAnswer answer = http.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> {
                        if (properties.accessToken() != null && !properties.accessToken().isBlank()) {
                            headers.setBearerAuth(properties.accessToken());
                        }
                    })
                    .body(body)
                    .retrieve()
                    .body(ExpoAnswer.class);
            return deadTokens(batch, answer);
        } catch (RestClientException e) {
            // A missed notification is a shame, not a disaster: the email still goes.
            log.warn("Could not send {} push notification(s): {}", batch.size(), e.getMessage());
            return List.of();
        }
    }

    private static List<String> deadTokens(List<PushMessage> batch, ExpoAnswer answer) {
        List<String> dead = new ArrayList<>();
        if (answer == null || answer.data() == null) {
            return dead;
        }
        for (int i = 0; i < answer.data().size() && i < batch.size(); i++) {
            Ticket ticket = answer.data().get(i);
            if ("error".equals(ticket.status()) && ticket.details() != null
                    && "DeviceNotRegistered".equals(ticket.details().error())) {
                dead.add(batch.get(i).to());
            }
        }
        return dead;
    }

    /** The parts of Expo's answer we read. Anything else in it is ignored. */
    record ExpoAnswer(List<Ticket> data) {
    }

    record Ticket(String status, String message, Details details) {
    }

    record Details(String error) {
    }
}
