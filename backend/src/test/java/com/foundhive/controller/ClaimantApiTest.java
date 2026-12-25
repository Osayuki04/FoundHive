package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts.Account;
import com.foundhive.support.TestAccounts.Claimant;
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
 * Lesson 11: members of the public log in with an emailed code, and report what they lost.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ClaimantApiTest {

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
        owner = accounts.newOwner("lost");
        String body = mvc.perform(get(owner.base()).header("Authorization", owner.bearer()))
                .andReturn().getResponse().getContentAsString();
        box = "/api/v1/public/boxes/" + JsonPath.read(body, "$.publicCode");
    }

    @Test
    void aCodeDiesAfterFiveWrongGuesses() throws Exception {
        String email = "guesser-" + System.nanoTime() + "@example.com";
        mvc.perform(post("/api/v1/public/login-code").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\"}"))
                .andExpect(status().isAccepted());
        String code = emails.loginCodeFor(email);
        String wrong = code.equals("000000") ? "111111" : "000000";
        for (int i = 0; i < 5; i++) {
            logIn(email, wrong).andExpect(status().isUnauthorized());
        }
        // Even the right code is refused now.
        logIn(email, code).andExpect(status().isUnauthorized());

        // Asking again gives a fresh code that works.
        assertThat(accounts.claimantLogIn(email).accessToken()).isNotBlank();
    }

    @Test
    void aCodeWorksOnlyOnce() throws Exception {
        Claimant claimant = accounts.newClaimant();
        logIn(claimant.email(), emails.loginCodeFor(claimant.email())).andExpect(status().isUnauthorized());
    }

    @Test
    void aClaimantCantOpenStaffAddressesAndStaffCantFileReports() throws Exception {
        Claimant claimant = accounts.newClaimant();
        mvc.perform(get(owner.base() + "/items").header("Authorization", claimant.bearer()))
                .andExpect(status().isNotFound());
        mvc.perform(post(box + "/lost-reports").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(umbrellaReport()))
                .andExpect(status().isForbidden());
        mvc.perform(post(box + "/lost-reports").contentType(MediaType.APPLICATION_JSON).content(umbrellaReport()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void filingAReportShowsItemsAlreadyInTheBox() throws Exception {
        addItem("{\"category\": \"OTHER\", \"name\": \"Blue umbrella\", \"dateFound\": \"2026-12-02\"}");
        addItem("{\"category\": \"OTHER\", \"name\": \"Water bottle\", \"dateFound\": \"2026-12-02\"}");
        Claimant claimant = accounts.newClaimant();

        mvc.perform(post(box + "/lost-reports").header("Authorization", claimant.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(umbrellaReport()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.possibleMatches", hasSize(1)))
                .andExpect(jsonPath("$.possibleMatches[0].name").value("Blue umbrella"));

        mvc.perform(get(owner.base() + "/lost-reports").header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].email").value(claimant.email()));
    }

    @Test
    void whenAMatchingItemIsAddedLaterTheyGetOneEmail() throws Exception {
        Claimant claimant = accounts.newClaimant();
        String report = JsonPath.read(mvc.perform(post(box + "/lost-reports")
                        .header("Authorization", claimant.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(umbrellaReport()))
                .andExpect(jsonPath("$.possibleMatches", hasSize(0)))
                .andReturn().getResponse().getContentAsString(), "$.id");
        int before = emails.sentTo(claimant.email()).size();

        addItem("{\"category\": \"BAG\", \"name\": \"Blue rucksack\", \"dateFound\": \"2026-12-03\"}");
        assertThat(emails.sentTo(claimant.email())).hasSize(before);           // wrong category

        addItem("{\"category\": \"OTHER\", \"name\": \"Umbrella\", \"description\": \"Navy, folding\", "
                + "\"dateFound\": \"2026-12-03\"}");
        assertThat(emails.sentTo(claimant.email())).hasSize(before + 1);
        assertThat(emails.lastTo(claimant.email()).subject()).startsWith("Was this yours?");
        assertThat(emails.lastTo(claimant.email()).body()).contains("Umbrella").contains(box.substring(21));

        // Closed reports get no more emails.
        mvc.perform(post("/api/v1/public/me/lost-reports/" + report + "/close")
                        .header("Authorization", claimant.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
        addItem("{\"category\": \"OTHER\", \"name\": \"Blue umbrella\", \"dateFound\": \"2026-12-04\"}");
        assertThat(emails.sentTo(claimant.email())).hasSize(before + 1);
    }

    @Test
    void youOnlySeeAndCloseYourOwnReportsAndRefreshKeepsYouAClaimant() throws Exception {
        Claimant sam = accounts.newClaimant();
        Claimant alex = accounts.newClaimant();
        String report = JsonPath.read(mvc.perform(post(box + "/lost-reports").header("Authorization", sam.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(umbrellaReport()))
                .andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/v1/public/me/lost-reports").header("Authorization", alex.bearer()))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(post("/api/v1/public/me/lost-reports/" + report + "/close").header("Authorization", alex.bearer()))
                .andExpect(status().isNotFound());

        String refreshed = mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + sam.refreshToken() + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        mvc.perform(get("/api/v1/public/me/lost-reports")
                        .header("Authorization", "Bearer " + JsonPath.read(refreshed, "$.accessToken")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    // ---- helpers ----

    private static String umbrellaReport() {
        return """
                {"category": "OTHER", "description": "Blue umbrella with a wooden handle",
                 "dateLost": "2026-12-01", "whereLost": "Library, second floor"}
                """;
    }

    private void addItem(String json) throws Exception {
        mvc.perform(post(owner.base() + "/items").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
    }

    private org.springframework.test.web.servlet.ResultActions logIn(String email, String code) throws Exception {
        return mvc.perform(post("/api/v1/public/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"" + email + "\", \"code\": \"" + code + "\"}"));
    }

    @Test
    void staffSeeTheReportsThatLookLikeAnItemBestFirst() throws Exception {
        Claimant close = accounts.newClaimant();
        Claimant vague = accounts.newClaimant();
        mvc.perform(post(box + "/lost-reports").header("Authorization", vague.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"BAG\", \"description\": \"A rucksack\", \"dateLost\": \"2026-12-01\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post(box + "/lost-reports").header("Authorization", close.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"BAG\", \"description\": \"Navy rucksack, Eastpak\", "
                                + "\"dateLost\": \"2026-12-01\", \"whereLost\": \"terrace\"}"))
                .andExpect(status().isCreated());
        String body = mvc.perform(post(owner.base() + "/items").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"BAG\", \"name\": \"Rucksack\", \"dateFound\": \"2026-12-02\", "
                                + "\"colour\": \"Navy\", \"brand\": \"Eastpak\", \"building\": \"Terrace\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mvc.perform(get(owner.base() + "/items/" + id + "/possible-owners").header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].email").value(close.email()))
                .andExpect(jsonPath("$[1].email").value(vague.email()));
    }
}
