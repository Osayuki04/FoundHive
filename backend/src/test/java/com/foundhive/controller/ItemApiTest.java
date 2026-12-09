package com.foundhive.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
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
 * Tests the item API from the outside, the way the mobile app will use it:
 * real controller, real service, real database (in Docker). Only the network is pretend (MockMvc).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ItemApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    private Account owner;
    private String items;

    /**
     * Every test gets its own brand-new institution with a logged-in owner (lesson 6), so tests
     * never see each other's items.
     */
    @BeforeEach
    void createInstitution() throws Exception {
        owner = new TestAccounts(mvc, emails).newOwner("box");
        items = owner.base() + "/items";
    }

    @Test
    void addingAnItemAnswers201WithTheNewItem() throws Exception {
        mvc.perform(post(items).header("Authorization", owner.bearer()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"category": "KEYS", "name": "Car keys", "dateFound": "2026-12-01",
                         "numberOfKeys": 2, "hasKeyring": true, "building": "Library"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(items + "/")))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.category").value("Keys"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-31"))
                .andExpect(jsonPath("$.status").value("HELD"))
                .andExpect(jsonPath("$.building").value("Library"))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void brokenRulesAnswer400WithAMessagePerField() throws Exception {
        mvc.perform(post(items).header("Authorization", owner.bearer()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"category": "OTHER", "name": "", "dateFound": "2999-01-01"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").value("Give the item a name"))
                .andExpect(jsonPath("$.errors.dateFound").value("The date found can't be in the future"));
    }

    @Test
    void keysWithoutACountAnswer400() throws Exception {
        mvc.perform(post(items).header("Authorization", owner.bearer()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"category": "KEYS", "name": "Keys", "dateFound": "2026-12-01"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Keys must say how many keys there are (numberOfKeys)"));
    }

    @Test
    void unknownItemAnswers404ProblemDetails() throws Exception {
        mvc.perform(get(items + "/" + UUID.randomUUID()).header("Authorization", owner.bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Item not found"));
    }

    @Test
    void listComesInPages() throws Exception {
        addItem("Umbrella", "2026-11-20");
        addItem("Water bottle", "2026-12-02");
        addItem("Lunch box", "2026-12-01");

        mvc.perform(get(items).header("Authorization", owner.bearer()).param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Water bottle"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mvc.perform(get(items).header("Authorization", owner.bearer()).param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Umbrella"));
    }

    @Test
    void hugePageSizeIsRefused() throws Exception {
        mvc.perform(get(items).header("Authorization", owner.bearer()).param("size", "5000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changingAnItemWithAnOldVersionAnswers409() throws Exception {
        String id = addItem("Phone", "2026-12-01");

        mvc.perform(put(items + "/" + id + "/status").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"RETURNED\", \"version\": 0, \"note\": \"Owner came to the desk\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.statusNote").value("Owner came to the desk"))
                .andExpect(jsonPath("$.version").value(1));

        // Someone else still has the page open from before, showing version 0.
        mvc.perform(put(items + "/" + id + "/status").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"RETURNED\", \"version\": 0}"))
                .andExpect(status().isConflict());

        // Even with the right version, a returned item can't be returned again.
        mvc.perform(put(items + "/" + id + "/status").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"RETURNED\", \"version\": 1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("This item is already returned."));
    }

    private String addItem(String name, String dateFound) throws Exception {
        String body = mvc.perform(post(items).header("Authorization", owner.bearer()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"category": "OTHER", "name": "%s", "dateFound": "%s"}
                        """.formatted(name, dateFound)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
