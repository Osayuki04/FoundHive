package com.foundhive.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts;
import com.foundhive.support.TestAccounts.Account;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The public directory of institutions: no login, search by name, only finished sign-ups.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PublicInstitutionApiTest {

    private static final String DIRECTORY = "/api/v1/public/institutions";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Test
    void searchFindsAnInstitutionByPartOfItsNameWithItsCodeAndItemCount() throws Exception {
        // A unique name, so the search finds exactly this one.
        String slug = "dir-" + UUID.randomUUID().toString().substring(0, 8);
        String institution = "Harbour Gym " + slug;
        String email = slug + "@example.com";
        mvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content("""
                        {"institutionName": "%s", "slug": "%s", "yourName": "Pat",
                         "email": "%s", "password": "%s"}
                        """.formatted(institution, slug, email, TestAccounts.PASSWORD)))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/auth/verify-email").param("token", emails.verificationTokenFor(email)))
                .andExpect(status().isOk());
        Account owner = new TestAccounts(mvc, emails).logIn(slug, email);
        String code = JsonPath.read(mvc.perform(get(owner.base()).header("Authorization", owner.bearer()))
                .andReturn().getResponse().getContentAsString(), "$.publicCode");
        mvc.perform(post(owner.base() + "/items").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"OTHER\", \"name\": \"Mug\", \"dateFound\": \"2026-12-01\"}"))
                .andExpect(status().isCreated());

        mvc.perform(get(DIRECTORY).param("q", "  HARBOUR gym " + slug.toUpperCase() + " "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value(institution))
                .andExpect(jsonPath("$.content[0].publicCode").value(code))
                .andExpect(jsonPath("$.content[0].itemsInTheBox").value(1));
    }

    @Test
    void anInstitutionWhoseOwnerHasNotConfirmedTheirEmailIsNotListed() throws Exception {
        String slug = "unconfirmed-" + UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content("""
                        {"institutionName": "%s", "slug": "%s", "yourName": "Pat",
                         "email": "%s@example.com", "password": "%s"}
                        """.formatted(slug, slug, slug, TestAccounts.PASSWORD)))
                .andExpect(status().isCreated());

        mvc.perform(get(DIRECTORY).param("q", slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void wildcardsInTheSearchAreTreatedAsPlainText() throws Exception {
        mvc.perform(get(DIRECTORY).param("q", "%_%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void hugePagesAreRefused() throws Exception {
        mvc.perform(get(DIRECTORY).param("size", "500"))
                .andExpect(status().isBadRequest());
    }
}
