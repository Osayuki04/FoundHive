package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Lesson 5: signing up, the hashed password, and the "confirm your email" link.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SignupApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void signingUpCreatesTheInstitutionAndSendsALink() throws Exception {
        String slug = newSlug();
        String email = slug + "@example.com";

        signUp(slug, email)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/institutions/" + slug)))
                .andExpect(jsonPath("$.institution.slug").value(slug))
                .andExpect(jsonPath("$.email").value(email))
                // No tokens yet: you can't log in before confirming your email.
                .andExpect(jsonPath("$.accessToken").doesNotExist());

        RecordingEmailSender.SentEmail sent = emails.lastTo(email);
        assertThat(sent.subject()).isEqualTo("Confirm your email for FoundHive");
        assertThat(sent.body()).contains("/api/v1/auth/verify-email?token=");
    }

    @Test
    void thePasswordIsStoredOnlyAsABcryptHash() throws Exception {
        String slug = newSlug();
        signUp(slug, slug + "@example.com").andExpect(status().isCreated());

        String stored = jdbc.queryForObject("SELECT password_hash FROM users WHERE email = ?", String.class,
                slug + "@example.com");
        assertThat(stored).startsWith("$2a$").doesNotContain(TestAccounts.PASSWORD);
    }

    @Test
    void emailsAreStoredInLowercase() throws Exception {
        String slug = newSlug();
        signUp(slug, slug.toUpperCase() + "@Example.COM").andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM users WHERE email = ?", Integer.class,
                slug + "@example.com")).isEqualTo(1);
    }

    @Test
    void brokenRulesAnswer400WithAMessagePerField() throws Exception {
        mvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content("""
                        {"institutionName": "", "slug": "My Library!", "yourName": "Sam",
                         "email": "not-an-email", "password": "short"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.institutionName").value("Give the institution a name"))
                .andExpect(jsonPath("$.errors.slug").exists())
                .andExpect(jsonPath("$.errors.email").value("That doesn't look like an email address"))
                .andExpect(jsonPath("$.errors.password").value("Password must be 12 to 64 characters"));
    }

    @Test
    void aTakenShortNameOrEmailAnswers409() throws Exception {
        String slug = newSlug();
        signUp(slug, slug + "@example.com").andExpect(status().isCreated());

        signUp(slug, newSlug() + "@example.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("The short name '" + slug + "' is already taken"));
        signUp(newSlug(), slug.toUpperCase() + "@example.com")
                .andExpect(status().isConflict());
    }

    /**
     * The transaction test: the email is taken, so the whole sign-up is refused, and the new
     * institution must not be left behind on its own.
     */
    @Test
    void aFailedSignUpLeavesNothingBehind() throws Exception {
        String first = newSlug();
        signUp(first, first + "@example.com").andExpect(status().isCreated());

        String second = newSlug();
        signUp(second, first + "@example.com").andExpect(status().isConflict());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM institutions WHERE slug = ?", Integer.class, second))
                .isZero();
    }

    @Test
    void theLinkConfirmsTheEmailOnlyOnce() throws Exception {
        String slug = newSlug();
        String email = slug + "@example.com";
        signUp(slug, email).andExpect(status().isCreated());
        String token = emails.verificationTokenFor(email);

        mvc.perform(get("/api/v1/auth/verify-email").param("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Your email is confirmed. You can log in now."));
        mvc.perform(get("/api/v1/auth/verify-email").param("token", token))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/auth/verify-email").param("token", "made-up-code"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anExpiredLinkDoesNotWork() throws Exception {
        String slug = newSlug();
        String email = slug + "@example.com";
        signUp(slug, email).andExpect(status().isCreated());
        // Pretend the link was sent two days ago.
        jdbc.update("UPDATE email_verifications SET expires_at = now() - interval '1 day' "
                + "WHERE user_id = (SELECT id FROM users WHERE email = ?)", email);

        mvc.perform(get("/api/v1/auth/verify-email").param("token", emails.verificationTokenFor(email)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theCodeIsStoredOnlyAsAHash() throws Exception {
        String slug = newSlug();
        String email = slug + "@example.com";
        signUp(slug, email).andExpect(status().isCreated());

        String stored = jdbc.queryForObject("SELECT token_hash FROM email_verifications "
                + "WHERE user_id = (SELECT id FROM users WHERE email = ?)", String.class, email);
        assertThat(stored).hasSize(64).isNotEqualTo(emails.verificationTokenFor(email));
    }

    /** Same answer for every address, so nobody can use it to find out who has signed up. */
    @Test
    void askingForANewLinkAlwaysGivesTheSameAnswer() throws Exception {
        String slug = newSlug();
        String email = slug + "@example.com";
        signUp(slug, email).andExpect(status().isCreated());
        String nobody = "nobody-" + UUID.randomUUID() + "@example.com";

        String forReal = resend(email);
        String forNobody = resend(nobody);

        assertThat(forReal).isEqualTo(forNobody);
        assertThat(emails.sentTo(email)).hasSize(2);
        assertThat(emails.sentTo(nobody)).isEmpty();
    }

    private String resend(String email) throws Exception {
        return mvc.perform(post("/api/v1/auth/resend-verification").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\"}"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
    }

    private ResultActions signUp(String slug, String email) throws Exception {
        return mvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content("""
                {"institutionName": "Test library", "slug": "%s", "yourName": "Alex",
                 "email": "%s", "password": "%s"}
                """.formatted(slug, email, TestAccounts.PASSWORD)));
    }

    private static String newSlug() {
        return "lib-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
