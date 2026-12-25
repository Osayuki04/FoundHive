package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.job.OverdueItemsJob;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts.Account;
import com.foundhive.support.TestAccounts;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Lesson 8: an item's life after it is added. Editing it, closing it, and the nightly overdue job.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ItemLifecycleApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private OverdueItemsJob overdueJob;

    private Account owner;
    private String items;

    @BeforeEach
    void createInstitution() throws Exception {
        owner = new TestAccounts(mvc, emails).newOwner("life");
        items = owner.base() + "/items";
    }

    private String add(String json) throws Exception {
        String body = mvc.perform(post(items).header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void privateDetailsAndAChosenDueDateAreSaved() throws Exception {
        String id = add("""
                {"category": "OTHER", "name": "Blue umbrella", "dateFound": "2026-12-01",
                 "privateDetails": "Initials R.K. on the handle", "dueDate": "2027-01-15"}
                """);
        mvc.perform(get(items + "/" + id).header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.privateDetails").value("Initials R.K. on the handle"))
                .andExpect(jsonPath("$.dueDate").value("2027-01-15"))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.addedBy").value(owner.userId().toString()));
    }

    @Test
    void anItemCanGoToThePoliceWhileItsWaitingButNotTwice() throws Exception {
        String id = add("""
                {"category": "DOCUMENT", "name": "Passport", "dateFound": "2026-12-01",
                 "documentType": "Passport", "ownerName": "A. Person"}
                """);
        mvc.perform(put(items + "/" + id + "/status").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"HANDED_TO_POLICE\", \"version\": 0, \"note\": \"Ref 123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HANDED_TO_POLICE"));
        mvc.perform(put(items + "/" + id + "/status").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"HANDED_TO_POLICE\", \"version\": 1}"))
                .andExpect(status().isConflict());
    }

    @Test
    void whereAnItemIsKeptIsSavedAndADeskMustBeOurs() throws Exception {
        String deskBody = mvc.perform(post(owner.base() + "/desks").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Front counter\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String desk = JsonPath.read(deskBody, "$.id");
        String id = add("{\"category\": \"OTHER\", \"name\": \"Umbrella\", \"dateFound\": \"2026-12-01\", "
                + "\"deskId\": \"" + desk + "\", \"storedAt\": \"Drawer 2\"}");
        mvc.perform(get(items + "/" + id).header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.deskId").value(desk))
                .andExpect(jsonPath("$.storedAt").value("Drawer 2"));

        Account other = new TestAccounts(mvc, emails).newOwner("other-desk");
        mvc.perform(post(other.base() + "/items").header("Authorization", other.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"OTHER\", \"name\": \"Hat\", \"dateFound\": \"2026-12-01\", "
                                + "\"deskId\": \"" + desk + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void editingNeedsTheCurrentVersion() throws Exception {
        String id = add("""
                {"category": "OTHER", "name": "Scarf", "dateFound": "2026-12-01"}
                """);
        mvc.perform(patch(items + "/" + id).header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": 0, \"description\": \"Red and green stripes\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Red and green stripes"))
                .andExpect(jsonPath("$.version").value(1));
        mvc.perform(patch(items + "/" + id).header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": 0, \"description\": \"Something else\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void youCanOnlyDisposeOfAnOverdueItem() throws Exception {
        String id = add("""
                {"category": "OTHER", "name": "Water bottle", "dateFound": "2026-12-01"}
                """);
        mvc.perform(put(items + "/" + id + "/status").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"DISPOSED\", \"version\": 0}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith("Only overdue items can be disposed.")));
    }

    @Test
    void theNightlyJobMarksOldItemsOverdueAndEmailsTheStaff() throws Exception {
        // A document found in October is due a week later, so it is long past due today.
        String id = add("""
                {"category": "DOCUMENT", "name": "Passport", "dateFound": "2026-10-01",
                 "documentType": "Passport"}
                """);
        int before = emails.sentTo(owner.email()).size();

        assertThat(overdueJob.run()).isGreaterThanOrEqualTo(1);

        mvc.perform(get(items + "/" + id).header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.status").value("OVERDUE"))
                .andExpect(jsonPath("$.overdue").value(true));
        assertThat(emails.sentTo(owner.email())).hasSize(before + 1);
        assertThat(emails.lastTo(owner.email()).subject()).contains("1 item(s) now overdue");
        assertThat(emails.lastTo(owner.email()).body()).contains("Passport");
        mvc.perform(get(owner.base() + "/audit").header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.content[0].action").value("ITEM_OVERDUE"))
                .andExpect(jsonPath("$.content[0].actorUserId").doesNotExist());

        // Running it again changes nothing: the item is no longer HELD.
        int emailsNow = emails.sentTo(owner.email()).size();
        overdueJob.run();
        assertThat(emails.sentTo(owner.email())).hasSize(emailsNow);

        // Giving it more time puts it back to HELD.
        String version = JsonPath.read(mvc.perform(get(items + "/" + id).header("Authorization", owner.bearer()))
                .andReturn().getResponse().getContentAsString(), "$.version").toString();
        mvc.perform(patch(items + "/" + id).header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": " + version + ", \"dueDate\": \"2099-01-01\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HELD"))
                .andExpect(jsonPath("$.overdue").value(false));
    }
}
