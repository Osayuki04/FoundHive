package com.foundhive.controller;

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

/**
 * Tests the desk API from the outside: real controller, service and database (in Docker).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DeskApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    private TestAccounts accounts;
    private Account owner;
    private String desks;

    /**
     * Every test gets its own brand-new institution, so tests never see each other's desks.
     * Since lesson 6 it also has a logged-in owner, whose token goes with every request.
     */
    @BeforeEach
    void createInstitution() throws Exception {
        accounts = new TestAccounts(mvc, emails);
        owner = accounts.newOwner("desk-test");
        desks = owner.base() + "/desks";
    }

    @Test
    void addingADeskAnswers201WithTheNewDesk() throws Exception {
        mvc.perform(post(desks).header("Authorization", owner.bearer()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Library front desk", "openingHours": "Mon-Fri 9am-5pm"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(desks + "/")))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Library front desk"))
                .andExpect(jsonPath("$.openingHours").value("Mon-Fri 9am-5pm"))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void openingHoursAreOptional() throws Exception {
        mvc.perform(post(desks).header("Authorization", owner.bearer()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Reception", "openingHours": "  "}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.openingHours").doesNotExist());
    }

    @Test
    void brokenRulesAnswer400WithAMessagePerField() throws Exception {
        mvc.perform(post(desks).header("Authorization", owner.bearer()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "", "openingHours": "%s"}
                        """.formatted("x".repeat(121))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Give the desk a name"))
                .andExpect(jsonPath("$.errors.openingHours")
                        .value("Opening hours must be 120 characters or fewer"));
    }

    @Test
    void getReturnsOneDesk() throws Exception {
        String id = addDesk(owner, "Gym reception");

        mvc.perform(get(desks + "/" + id).header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Gym reception"));
    }

    @Test
    void unknownDeskAnswers404() throws Exception {
        mvc.perform(get(desks + "/" + UUID.randomUUID()).header("Authorization", owner.bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Desk not found"));
    }

    @Test
    void listIsSortedByName() throws Exception {
        addDesk(owner, "Student union");
        addDesk(owner, "Atrium");
        addDesk(owner, "Library");

        mvc.perform(get(desks).header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("Atrium"))
                .andExpect(jsonPath("$[1].name").value("Library"))
                .andExpect(jsonPath("$[2].name").value("Student union"));
    }

    @Test
    void anotherInstitutionCannotSeeOurDesks() throws Exception {
        String deskId = addDesk(owner, "Our desk");
        Account other = accounts.newOwner("other");

        mvc.perform(get(other.base() + "/desks").header("Authorization", other.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        // 404, not 403: the other institution is not even told that this desk exists.
        mvc.perform(get(other.base() + "/desks/" + deskId).header("Authorization", other.bearer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownInstitutionAnswers404() throws Exception {
        mvc.perform(get("/api/v1/institutions/no-such-place/desks").header("Authorization", owner.bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Institution not found"));
    }

    private String addDesk(Account account, String name) throws Exception {
        String body = mvc.perform(post(account.base() + "/desks").header("Authorization", account.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
