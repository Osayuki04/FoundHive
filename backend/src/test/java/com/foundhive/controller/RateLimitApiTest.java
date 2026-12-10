package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.support.RecordingEmailSender;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Lesson 13: the rate limits, switched on (they're off for the other tests).
 *
 * <p>Each test pretends to come from its own IP address, so the tests don't use up each other's tries.
 */
@SpringBootTest(properties = "foundhive.rate-limits.enabled=true")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RateLimitApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Test
    void theEleventhLoginInAMinuteFromOneIpGets429() throws Exception {
        for (int i = 0; i < 10; i++) {
            logIn("someone" + i + "@example.com", from("10.0.0.1")).andExpect(status().isUnauthorized());
        }
        logIn("someone-else@example.com", from("10.0.0.1"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));

        // A different IP address has its own bucket.
        logIn("someone-else@example.com", from("10.0.0.2")).andExpect(status().isUnauthorized());
    }

    @Test
    void oneEmailGetsFiveTriesWhateverIpTheyComeFrom() throws Exception {
        for (int i = 0; i < 5; i++) {
            logIn("target@example.com", from("10.1.0." + i)).andExpect(status().isUnauthorized());
        }
        logIn("target@example.com", from("10.1.0.99")).andExpect(status().isTooManyRequests());
    }

    @Test
    void askingForTooManyCodesLooksTheSameButSendsNothing() throws Exception {
        String email = "inbox-" + System.nanoTime() + "@example.com";
        for (int i = 0; i < 4; i++) {
            mvc.perform(post("/api/v1/public/login-code").with(from("10.2.0." + i))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"" + email + "\"}"))
                    .andExpect(status().isAccepted());
        }
        assertThat(emails.sentTo(email)).hasSize(3);
    }

    // ---- helpers ----

    private ResultActions logIn(String email, RequestPostProcessor ip) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").with(ip).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"" + email + "\", \"password\": \"wrong-password-123\"}"));
    }

    /** Makes the request look as if it came from this IP address. */
    private static RequestPostProcessor from(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }
}
