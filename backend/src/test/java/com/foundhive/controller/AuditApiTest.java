package com.foundhive.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts;
import com.foundhive.support.TestAccounts.Account;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Lesson 7: the audit log writes itself, newest first, one institution at a time.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuditApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    private TestAccounts accounts;
    private Account owner;

    @BeforeEach
    void setUp() throws Exception {
        accounts = new TestAccounts(mvc, emails);
        owner = accounts.newOwner("audit");
    }

    @Test
    void everyImportantActionIsWrittenDown() throws Exception {
        mvc.perform(post(owner.base() + "/items").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"OTHER\", \"name\": \"Umbrella\", \"dateFound\": \"2026-12-01\"}"))
                .andExpect(status().isCreated());

        mvc.perform(get(owner.base() + "/audit").header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                // Newest first: added the item, logged in, confirmed the email, signed up.
                .andExpect(jsonPath("$.content[0].action").value("ITEM_ADDED"))
                .andExpect(jsonPath("$.content[0].details").value("Added \"Umbrella\""))
                .andExpect(jsonPath("$.content[0].actorUserId").value(owner.userId().toString()))
                .andExpect(jsonPath("$.content[1].action").value("LOGGED_IN"))
                .andExpect(jsonPath("$.content[2].action").value("EMAIL_VERIFIED"))
                .andExpect(jsonPath("$.content[3].action").value("INSTITUTION_CREATED"))
                .andExpect(jsonPath("$.totalElements").value(4));
    }

    @Test
    void eachInstitutionOnlySeesItsOwnLog() throws Exception {
        Account gym = accounts.newOwner("gym");
        mvc.perform(post(gym.base() + "/items").header("Authorization", gym.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"OTHER\", \"name\": \"Towel\", \"dateFound\": \"2026-12-01\"}"))
                .andExpect(status().isCreated());

        mvc.perform(get(owner.base() + "/audit").header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void codesAndPasswordsNeverReachTheLog() throws Exception {
        accounts.newMember(owner, com.foundhive.model.Role.STAFF);

        String log = mvc.perform(get(owner.base() + "/audit").header("Authorization", owner.bearer()))
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(log)
                .contains("STAFF_INVITED", "INVITATION_ACCEPTED")
                .doesNotContain(TestAccounts.PASSWORD);
    }
}
