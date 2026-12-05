package com.foundhive.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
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

    private String slug;
    private String desks;

    /**
     * Every test gets its own brand-new institution, so tests never see each other's desks.
     */
    @BeforeEach
    void createInstitution() throws Exception {
        slug = createInstitution("desk-test");
        desks = "/api/v1/institutions/" + slug + "/desks";
    }

    @Test
    void addingADeskAnswers201WithTheNewDesk() throws Exception {
        mvc.perform(post(desks).contentType(MediaType.APPLICATION_JSON).content("""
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
        mvc.perform(post(desks).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Reception", "openingHours": "  "}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.openingHours").doesNotExist());
    }

    @Test
    void brokenRulesAnswer400WithAMessagePerField() throws Exception {
        mvc.perform(post(desks).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "", "openingHours": "%s"}
                        """.formatted("x".repeat(121))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Give the desk a name"))
                .andExpect(jsonPath("$.errors.openingHours")
                        .value("Opening hours must be 120 characters or fewer"));
    }

    @Test
    void getReturnsOneDesk() throws Exception {
        String id = addDesk(slug, "Gym reception");

        mvc.perform(get(desks + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Gym reception"));
    }

    @Test
    void unknownDeskAnswers404() throws Exception {
        mvc.perform(get(desks + "/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Desk not found"));
    }

    @Test
    void listIsSortedByName() throws Exception {
        addDesk(slug, "Student union");
        addDesk(slug, "Atrium");
        addDesk(slug, "Library");

        mvc.perform(get(desks))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("Atrium"))
                .andExpect(jsonPath("$[1].name").value("Library"))
                .andExpect(jsonPath("$[2].name").value("Student union"));
    }

    @Test
    void anotherInstitutionCannotSeeOurDesks() throws Exception {
        String deskId = addDesk(slug, "Our desk");
        String other = createInstitution("other");

        mvc.perform(get("/api/v1/institutions/" + other + "/desks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        // 404, not 403: the other institution is not even told that this desk exists.
        mvc.perform(get("/api/v1/institutions/" + other + "/desks/" + deskId))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownInstitutionAnswers404() throws Exception {
        mvc.perform(get("/api/v1/institutions/no-such-place/desks"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Institution not found"));
    }

    private String createInstitution(String prefix) throws Exception {
        String newSlug = prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/api/v1/institutions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + prefix + "\", \"slug\": \"" + newSlug + "\"}"))
                .andExpect(status().isCreated());
        return newSlug;
    }

    private String addDesk(String institutionSlug, String name) throws Exception {
        String body = mvc.perform(post("/api/v1/institutions/" + institutionSlug + "/desks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
