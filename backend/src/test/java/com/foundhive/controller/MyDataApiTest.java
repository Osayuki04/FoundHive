package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts;
import com.foundhive.support.TestAccounts.Account;
import com.foundhive.support.TestAccounts.Claimant;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Lesson 21: "show me my data" and "delete my account".
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MyDataApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private JdbcTemplate jdbc;

    private TestAccounts accounts;
    private Account owner;
    private String box;

    @BeforeEach
    void createInstitution() throws Exception {
        accounts = new TestAccounts(mvc, emails);
        owner = accounts.newOwner("privacy");
        box = "/api/v1/public/boxes/" + JsonPath.read(mvc.perform(get(owner.base())
                .header("Authorization", owner.bearer())).andReturn().getResponse().getContentAsString(), "$.publicCode");
    }

    @Test
    void iCanSeeEverythingYouHoldAboutMe() throws Exception {
        Claimant sam = accounts.newClaimant();
        claim(sam, addItem("Blue scarf"));
        report(sam);

        mvc.perform(get("/api/v1/public/me/data").header("Authorization", sam.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(sam.email()))
                .andExpect(jsonPath("$.claims", hasSize(1)))
                .andExpect(jsonPath("$.claims[0].description").value("Blue, with a hole near one end."))
                .andExpect(jsonPath("$.claims[0].institutionName").value("privacy"))
                .andExpect(jsonPath("$.lostReports", hasSize(1)));
    }

    @Test
    void deletingMyAccountForgetsMeAndPutsTheItemBack() throws Exception {
        Claimant sam = accounts.newClaimant();
        String item = addItem("Blue scarf");
        String claimId = claim(sam, item);
        report(sam);
        // Staff approved it, so the item is waiting for Sam at the desk.
        mvc.perform(post(owner.base() + "/claims/" + claimId + "/approve").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\": 0}"))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/v1/public/me").header("Authorization", sam.bearer()))
                .andExpect(status().isNoContent());

        // The claim stays for the institution's records, withdrawn and without Sam's answers.
        mvc.perform(get(owner.base() + "/claims/" + claimId).header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.status").value("WITHDRAWN"))
                .andExpect(jsonPath("$.fullName").doesNotExist())
                .andExpect(jsonPath("$.description").doesNotExist())
                .andExpect(jsonPath("$.claimantEmail").value(org.hamcrest.Matchers.endsWith("@deleted.invalid")));
        // The scarf is back in the box for its real owner.
        mvc.perform(get(owner.base() + "/items/" + item).header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.status").value("HELD"));
        // No reports, no way to sign in again with the old tokens, and no email left anywhere.
        assertThat(jdbc.queryForObject(
                "select count(*) from lost_reports where claimant_id = (select claimant_id from claims where id = ?::uuid)",
                Integer.class, claimId)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from claimants where email = ?", Integer.class, sam.email()))
                .isZero();
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + sam.refreshToken() + "\"}"))
                .andExpect(status().isUnauthorized());

        // Signing in again with the same email starts a brand-new, empty account.
        Claimant samAgain = accounts.claimantLogIn(sam.email());
        mvc.perform(get("/api/v1/public/me/data").header("Authorization", samAgain.bearer()))
                .andExpect(jsonPath("$.claims", hasSize(0)))
                .andExpect(jsonPath("$.lostReports", hasSize(0)));
    }

    @Test
    void staffCantUseThePublicPrivacyEndpoints() throws Exception {
        mvc.perform(delete("/api/v1/public/me").header("Authorization", owner.bearer()))
                .andExpect(status().isForbidden());
    }

    private String addItem(String name) throws Exception {
        return JsonPath.read(mvc.perform(post(owner.base() + "/items").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"CLOTHING\", \"name\": \"" + name + "\", \"dateFound\": \"2026-12-02\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String claim(Claimant claimant, String itemId) throws Exception {
        return JsonPath.read(mvc.perform(post(box + "/items/" + itemId + "/claims")
                        .header("Authorization", claimant.bearer()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\": \"Sam Example\", \"description\": \"Blue, with a hole near one end.\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private void report(Claimant claimant) throws Exception {
        mvc.perform(post(box + "/lost-reports").header("Authorization", claimant.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"KEYS\", \"description\": \"Three keys on a red ring\", \"dateLost\": \"2026-12-01\"}"))
                .andExpect(status().isCreated());
    }
}
