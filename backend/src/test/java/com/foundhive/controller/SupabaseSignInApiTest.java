package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.exception.UnauthorizedException;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.security.SupabaseAuth;
import com.foundhive.security.SupabaseAuth.SupabaseUser;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Signing in with Google or Microsoft through Supabase. Supabase itself is replaced by a stand-in that
 * answers "this token proves this email"; {@code SupabaseAuthTest} covers which Supabase answers we accept.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SupabaseSignInApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private ClaimantRepository claimants;

    @MockitoBean
    private SupabaseAuth supabase;

    private Account owner;

    @BeforeEach
    void setUp() throws Exception {
        owner = new TestAccounts(mvc, emails).newOwner("oauth");
    }

    private ResultActions signIn(String as) throws Exception {
        return mvc.perform(post("/api/v1/auth/supabase").contentType(MediaType.APPLICATION_JSON)
                .content("{\"accessToken\": \"supabase-token\", \"as\": \"" + as + "\"}"));
    }

    @Test
    void staffWithAnAccountGetFoundHiveTokensForTheirInstitution() throws Exception {
        given(supabase.verify("supabase-token")).willReturn(new SupabaseUser(owner.email(), "google"));

        String body = signIn("STAFF").andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String accessToken = JsonPath.read(body, "$.accessToken");
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(owner.email()))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.institution.slug").value(owner.slug()));

        // The refresh token works like any other login's.
        String refreshToken = JsonPath.read(body, "$.refreshToken");
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshToken + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void signingInNeverMakesAStaffAccount() throws Exception {
        given(supabase.verify(anyString())).willReturn(new SupabaseUser("stranger@example.com", "azure"));

        signIn("STAFF").andExpect(status().isUnauthorized());
    }

    @Test
    void aMemberOfThePublicGetsAnAccountTheFirstTime() throws Exception {
        String email = "visitor-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        given(supabase.verify(anyString())).willReturn(new SupabaseUser(email, "google"));

        signIn("CLAIMANT").andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty());
        signIn("CLAIMANT").andExpect(status().isOk());

        assertThat(claimants.findByEmail(email)).isPresent();
    }

    @Test
    void aSignInSupabaseRefusesIsRefused() throws Exception {
        given(supabase.verify(anyString())).willThrow(new UnauthorizedException("That sign-in has expired."));

        signIn("CLAIMANT").andExpect(status().isUnauthorized());
    }

    @Test
    void bothFieldsAreNeeded() throws Exception {
        mvc.perform(post("/api/v1/auth/supabase").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
