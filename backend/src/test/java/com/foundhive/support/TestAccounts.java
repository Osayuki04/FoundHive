package com.foundhive.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.model.Role;
import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Makes logged-in test users the real way: sign up, open the email link, log in. Tests use it so they
 * can focus on what they're testing, not on logging in.
 */
public class TestAccounts {

    public static final String PASSWORD = "correct-horse-battery";

    /** One logged-in person. Use {@link #bearer()} as the Authorization header. */
    public record Account(String slug, String email, UUID userId, String accessToken, String refreshToken) {

        public String bearer() {
            return "Bearer " + accessToken;
        }

        public String base() {
            return "/api/v1/institutions/" + slug;
        }
    }

    /** Lesson 11: a logged-in member of the public. */
    public record Claimant(String email, String accessToken, String refreshToken) {

        public String bearer() {
            return "Bearer " + accessToken;
        }
    }

    private final MockMvc mvc;
    private final RecordingEmailSender emails;

    public TestAccounts(MockMvc mvc, RecordingEmailSender emails) {
        this.mvc = mvc;
        this.emails = emails;
    }

    /** A brand-new institution with a confirmed, logged-in owner. */
    public Account newOwner(String prefix) throws Exception {
        String slug = prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
        String email = slug + "@example.com";
        mvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content("""
                        {"institutionName": "%s", "slug": "%s", "yourName": "Owner of %s",
                         "email": "%s", "password": "%s"}
                        """.formatted(prefix, slug, prefix, email, PASSWORD)))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/auth/verify-email").param("token", emails.verificationTokenFor(email)))
                .andExpect(status().isOk());
        return logIn(slug, email);
    }

    /** Someone the owner invited, who accepted and logged in. */
    public Account newMember(Account owner, Role role) throws Exception {
        String email = "member-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        mvc.perform(post(owner.base() + "/invitations").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"role\": \"" + role + "\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/invitations/accept").contentType(MediaType.APPLICATION_JSON).content("""
                        {"token": "%s", "yourName": "Sam", "password": "%s"}
                        """.formatted(emails.invitationTokenFor(email), PASSWORD)))
                .andExpect(status().isCreated());
        return logIn(owner.slug(), email);
    }

    public Account logIn(String slug, String email) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(body, "$.accessToken");
        String refreshToken = JsonPath.read(body, "$.refreshToken");
        String me = mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
                .andReturn().getResponse().getContentAsString();
        return new Account(slug, email, UUID.fromString(JsonPath.read(me, "$.id")), accessToken, refreshToken);
    }

    /** Lesson 11: someone who asked for a code and typed it in. */
    public Claimant newClaimant() throws Exception {
        String email = "lost-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        return claimantLogIn(email);
    }

    public Claimant claimantLogIn(String email) throws Exception {
        mvc.perform(post("/api/v1/public/login-code").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\"}"))
                .andExpect(status().isAccepted());
        String body = mvc.perform(post("/api/v1/public/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"code\": \"" + emails.loginCodeFor(email) + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return new Claimant(email, JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.refreshToken"));
    }
}
