package com.foundhive.controller;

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
import org.springframework.test.web.servlet.MockMvc;

/** "I found something here": the public files it, staff log it or dismiss it. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FoundReportApiTest {

    private static final String REPORT = """
            {"category": "OTHER", "description": "Black umbrella with a wooden handle",
             "dateFound": "2026-12-01", "whereFound": "Terrace", "handedIn": true}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    private TestAccounts accounts;
    private Account owner;
    private String box;

    @BeforeEach
    void createInstitution() throws Exception {
        accounts = new TestAccounts(mvc, emails);
        owner = accounts.newOwner("found");
        String body = mvc.perform(get(owner.base()).header("Authorization", owner.bearer()))
                .andReturn().getResponse().getContentAsString();
        box = "/api/v1/public/boxes/" + JsonPath.read(body, "$.publicCode");
    }

    @Test
    void aFinderReportsItAndStaffLogIt() throws Exception {
        Claimant finder = accounts.newClaimant();
        String body = mvc.perform(post(box + "/found-reports").header("Authorization", finder.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(REPORT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mvc.perform(get(owner.base() + "/found-reports").header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].email").value(finder.email()))
                .andExpect(jsonPath("$.content[0].handedIn").value(true));

        mvc.perform(post(owner.base() + "/found-reports/" + id + "/close").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\": \"LOGGED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LOGGED"));
        mvc.perform(post(owner.base() + "/found-reports/" + id + "/close").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\": \"DISMISSED\"}"))
                .andExpect(status().isConflict());
        mvc.perform(get(owner.base() + "/found-reports").header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void anotherInstitutionCantSeeOrCloseIt() throws Exception {
        Claimant finder = accounts.newClaimant();
        String body = mvc.perform(post(box + "/found-reports").header("Authorization", finder.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(REPORT))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        Account other = accounts.newOwner("elsewhere");
        mvc.perform(get(other.base() + "/found-reports").header("Authorization", other.bearer()))
                .andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(post(other.base() + "/found-reports/" + id + "/close").header("Authorization", other.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\": \"DISMISSED\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void youNeedToSignInAndStaffCantFileOne() throws Exception {
        mvc.perform(post(box + "/found-reports").contentType(MediaType.APPLICATION_JSON).content(REPORT))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(box + "/found-reports").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(REPORT))
                .andExpect(status().isForbidden());
    }

    @Test
    void deletingYourAccountKeepsTheReportButForgetsYou() throws Exception {
        Claimant finder = accounts.newClaimant();
        mvc.perform(post(box + "/found-reports").header("Authorization", finder.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(REPORT))
                .andExpect(status().isCreated());
        mvc.perform(delete("/api/v1/public/me").header("Authorization", finder.bearer()))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(get(owner.base() + "/found-reports").header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].email").doesNotExist());
    }
}
