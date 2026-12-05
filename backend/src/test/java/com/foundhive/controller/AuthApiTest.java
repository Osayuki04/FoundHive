package com.foundhive.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts;
import com.foundhive.support.TestAccounts.Account;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Lesson 6: logging in, access tokens, refresh tokens and logging out.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    private TestAccounts accounts;
    private Account owner;

    @BeforeEach
    void setUp() throws Exception {
        accounts = new TestAccounts(mvc, emails);
        owner = accounts.newOwner("auth");
    }

    @Test
    void loggingInGivesBothTokens() throws Exception {
        logIn(owner.email(), TestAccounts.PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(900))
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    /** A wrong password and an unknown email look exactly the same from the outside. */
    @Test
    void wrongPasswordAndUnknownEmailGetTheSameAnswer() throws Exception {
        logIn(owner.email(), "wrong-password-123")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email or password is wrong."));
        logIn("nobody-" + UUID.randomUUID() + "@example.com", "wrong-password-123")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email or password is wrong."));
    }

    @Test
    void youMustConfirmYourEmailBeforeLoggingIn() throws Exception {
        String slug = "unconfirmed-" + UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content("""
                        {"institutionName": "Gym", "slug": "%s", "yourName": "Jo",
                         "email": "%s@example.com", "password": "%s"}
                        """.formatted(slug, slug, TestAccounts.PASSWORD)))
                .andExpect(status().isCreated());

        logIn(slug + "@example.com", TestAccounts.PASSWORD)
                .andExpect(status().isForbidden());
    }

    @Test
    void meSaysWhoYouAre() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(owner.email()))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.institution.slug").value(owner.slug()));
    }

    @Test
    void noTokenOrABrokenTokenAnswers401() throws Exception {
        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }

    /** Change one letter in the middle of the token, and the signature no longer matches. */
    @Test
    void aChangedTokenIsRefused() throws Exception {
        String token = owner.accessToken();
        int middle = token.indexOf('.') + 5;
        char swapped = token.charAt(middle) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, middle) + swapped + token.substring(middle + 1);

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aRefreshTokenGivesANewPairAndWorksOnlyOnce() throws Exception {
        String body = refresh(owner.refreshToken())
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String newAccess = JsonPath.read(body, "$.accessToken");

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + newAccess))
                .andExpect(status().isOk());
        refresh(owner.refreshToken())
                .andExpect(status().isUnauthorized());
    }

    /**
     * Someone stole the old refresh token and used it after the real app already had. We can't tell
     * who is who, so the whole login ends: the newest refresh token stops working too.
     */
    @Test
    void reusingAnOldRefreshTokenEndsTheWholeLogin() throws Exception {
        String body = refresh(owner.refreshToken()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String newest = JsonPath.read(body, "$.refreshToken");

        refresh(owner.refreshToken()).andExpect(status().isUnauthorized());

        refresh(newest).andExpect(status().isUnauthorized());
    }

    @Test
    void loggingOutEndsTheRefreshToken() throws Exception {
        mvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + owner.refreshToken() + "\"}"))
                .andExpect(status().isNoContent());

        refresh(owner.refreshToken()).andExpect(status().isUnauthorized());
    }

    private ResultActions logIn(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"" + email + "\", \"password\": \"" + password + "\"}"));
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\": \"" + refreshToken + "\"}"));
    }
}
