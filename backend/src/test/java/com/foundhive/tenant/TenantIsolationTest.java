package com.foundhive.tenant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
 * The most important tests in the project: one institution must never see another's items.
 *
 * <p>Since lesson 6, each institution has a logged-in owner. The gym's owner uses the gym's token.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TenantIsolationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    private Account library;
    private Account gym;

    @BeforeEach
    void createTwoInstitutions() throws Exception {
        TestAccounts accounts = new TestAccounts(mvc, emails);
        library = accounts.newOwner("library");
        gym = accounts.newOwner("gym");
    }

    @Test
    void anItemIsOnlyListedInItsOwnInstitution() throws Exception {
        addItem(library, "Laptop");

        mvc.perform(get(library.base() + "/items").header("Authorization", library.bearer()))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get(gym.base() + "/items").header("Authorization", gym.bearer()))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void anotherInstitutionsItemAnswers404EvenWithItsId() throws Exception {
        String laptopId = addItem(library, "Laptop");

        // 404, not 403: the gym is not even told that this item exists.
        mvc.perform(get(gym.base() + "/items/" + laptopId).header("Authorization", gym.bearer()))
                .andExpect(status().isNotFound());
        mvc.perform(put(gym.base() + "/items/" + laptopId + "/status").header("Authorization", gym.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"RETURNED\", \"version\": 0}"))
                .andExpect(status().isNotFound());

        mvc.perform(get(library.base() + "/items/" + laptopId).header("Authorization", library.bearer()))
                .andExpect(status().isOk());
    }

    /**
     * Lesson 6: the gym's owner puts the library's short name in the address. The token says "gym",
     * the address says "library": the answer is 404, exactly as if the library didn't exist.
     */
    @Test
    void yourTokenOnlyWorksForYourOwnInstitution() throws Exception {
        addItem(library, "Laptop");

        mvc.perform(get(library.base() + "/items").header("Authorization", gym.bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Institution not found"));
        mvc.perform(get(library.base()).header("Authorization", gym.bearer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownInstitutionAnswers404() throws Exception {
        mvc.perform(get("/api/v1/institutions/no-such-place/items").header("Authorization", gym.bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Institution not found"));
    }

    @Test
    void withoutALoginYouGet401() throws Exception {
        mvc.perform(get(library.base() + "/items"))
                .andExpect(status().isUnauthorized());
    }

    private String addItem(Account account, String name) throws Exception {
        String body = mvc.perform(post(account.base() + "/items").header("Authorization", account.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"ELECTRONICS\", \"name\": \"" + name
                                + "\", \"dateFound\": \"2026-12-01\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
