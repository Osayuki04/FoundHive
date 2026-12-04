package com.foundhive.tenant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
 * The most important tests in the project: one institution must never see another's items.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TenantIsolationTest {

    @Autowired
    private MockMvc mvc;

    private String library;
    private String gym;

    @BeforeEach
    void createTwoInstitutions() throws Exception {
        library = createInstitution("library");
        gym = createInstitution("gym");
    }

    @Test
    void anItemIsOnlyListedInItsOwnInstitution() throws Exception {
        addItem(library, "Laptop");

        mvc.perform(get("/api/v1/institutions/" + library + "/items"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/v1/institutions/" + gym + "/items"))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void anotherInstitutionsItemAnswers404EvenWithItsId() throws Exception {
        String laptopId = addItem(library, "Laptop");

        // 404, not 403: the gym is not even told that this item exists.
        mvc.perform(get("/api/v1/institutions/" + gym + "/items/" + laptopId))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/institutions/" + gym + "/items/" + laptopId + "/claim")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\": 0}"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/institutions/" + library + "/items/" + laptopId))
                .andExpect(status().isOk());
    }

    @Test
    void unknownInstitutionAnswers404() throws Exception {
        mvc.perform(get("/api/v1/institutions/no-such-place/items"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Institution not found"));
    }

    @Test
    void shortNamesMustBeUniqueAndTidy() throws Exception {
        mvc.perform(post("/api/v1/institutions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Copycat\", \"slug\": \"" + library + "\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/institutions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Messy\", \"slug\": \"My Library!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.slug").exists());
    }

    private String createInstitution(String prefix) throws Exception {
        String slug = prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/api/v1/institutions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + prefix + "\", \"slug\": \"" + slug + "\"}"))
                .andExpect(status().isCreated());
        return slug;
    }

    private String addItem(String slug, String name) throws Exception {
        String body = mvc.perform(post("/api/v1/institutions/" + slug + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"ELECTRONICS\", \"name\": \"" + name
                                + "\", \"dateFound\": \"2026-12-01\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
