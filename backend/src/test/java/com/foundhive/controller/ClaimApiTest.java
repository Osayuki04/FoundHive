package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.job.ClaimsJob;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Lesson 12: claiming an item, from "this is mine" to "here you go".
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ClaimApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private ClaimsJob claimsJob;

    @Autowired
    private JdbcTemplate jdbc;

    private TestAccounts accounts;
    private Account owner;
    private String box;

    @BeforeEach
    void createInstitution() throws Exception {
        accounts = new TestAccounts(mvc, emails);
        owner = accounts.newOwner("claims");
        String body = mvc.perform(get(owner.base()).header("Authorization", owner.bearer()))
                .andReturn().getResponse().getContentAsString();
        box = "/api/v1/public/boxes/" + JsonPath.read(body, "$.publicCode");
    }

    @Test
    void fromClaimToPickup() throws Exception {
        Claimant sam = accounts.newClaimant();
        Claimant alex = accounts.newClaimant();
        // Sam reported it lost BEFORE it was handed in: good evidence.
        mvc.perform(post(box + "/lost-reports").header("Authorization", sam.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"category": "BAG", "description": "Green rucksack with a laptop inside",
                                 "dateLost": "2026-12-01"}
                                """))
                .andExpect(status().isCreated());
        String item = addItem("""
                {"category": "BAG", "name": "Green rucksack", "dateFound": "2026-12-02",
                 "privateDetails": "Dell laptop inside, sticker of a cat on the lid"}
                """);

        String samClaim = claim(sam, item, "My green rucksack. There's a Dell laptop in it with a cat sticker.")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn().getResponse().getContentAsString();
        String samClaimId = JsonPath.read(samClaim, "$.id");
        String alexClaimId = JsonPath.read(claim(alex, item, "It's a green rucksack, I lost it near the gym.")
                .andReturn().getResponse().getContentAsString(), "$.id");

        // Two people want it: contested.
        mvc.perform(get(owner.base() + "/claims").header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].contested").value(true));
        mvc.perform(get(owner.base() + "/claims/" + samClaimId).header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.item.privateDetails").value(containsString("cat on the lid")))
                .andExpect(jsonPath("$.otherOpenClaims").value(1))
                .andExpect(jsonPath("$.reportsBeforeItWasFound", hasSize(1)));
        mvc.perform(get(owner.base() + "/claims/" + alexClaimId).header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.reportsBeforeItWasFound", hasSize(0)));

        // Staff can't just mark it returned while people are claiming it.
        mvc.perform(put(owner.base() + "/items/" + item + "/status").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"RETURNED\", \"version\": 0}"))
                .andExpect(status().isConflict());

        mvc.perform(post(owner.base() + "/claims/" + samClaimId + "/approve").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\": 0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.item.status").value("CLAIMED"))
                .andExpect(jsonPath("$.pickupBy").isNotEmpty());
        assertThat(emails.lastTo(sam.email()).subject()).startsWith("Your claim was approved");
        assertThat(emails.lastTo(alex.email()).body()).contains("Another claim for this item was approved.");
        mvc.perform(get(box + "/items")).andExpect(jsonPath("$.content", hasSize(0)));

        // At the desk.
        String code = JsonPath.read(mvc.perform(post(box + "/claims/" + samClaimId + "/pickup-code")
                        .header("Authorization", sam.bearer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.code");
        pickup(code, false).andExpect(status().isBadRequest());
        pickup(code, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COLLECTED"))
                .andExpect(jsonPath("$.item.status").value("RETURNED"))
                .andExpect(jsonPath("$.item.statusNote").value(containsString("ID checked by")));
        pickup(code, true).andExpect(status().isNotFound());   // works once
    }

    @Test
    void rejectingNeedsAReasonAndTheClaimantReadsIt() throws Exception {
        Claimant sam = accounts.newClaimant();
        String item = addItem("{\"category\": \"OTHER\", \"name\": \"Umbrella\", \"dateFound\": \"2026-12-02\"}");
        String claimId = JsonPath.read(claim(sam, item, "A black umbrella, quite ordinary really.")
                .andReturn().getResponse().getContentAsString(), "$.id");

        decide(claimId, "reject", "{\"version\": 0}").andExpect(status().isBadRequest());
        decide(claimId, "reject", "{\"version\": 0, \"reason\": \"The umbrella we have is red, not black.\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        assertThat(emails.lastTo(sam.email()).body()).contains("The umbrella we have is red, not black.");
        decide(claimId, "approve", "{\"version\": 1}").andExpect(status().isConflict());
    }

    @Test
    void oneClaimPerPersonPerItemAndOnlyItemsInThisBox() throws Exception {
        Claimant sam = accounts.newClaimant();
        String item = addItem("{\"category\": \"OTHER\", \"name\": \"Scarf\", \"dateFound\": \"2026-12-02\"}");
        claim(sam, item, "Red and green striped wool scarf.").andExpect(status().isCreated());
        claim(sam, item, "Red and green striped wool scarf.").andExpect(status().isConflict());

        Account otherOwner = accounts.newOwner("other");
        String otherItem = JsonPath.read(mvc.perform(post(otherOwner.base() + "/items")
                        .header("Authorization", otherOwner.bearer()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"OTHER\", \"name\": \"Hat\", \"dateFound\": \"2026-12-02\"}"))
                .andReturn().getResponse().getContentAsString(), "$.id");
        claim(sam, otherItem, "A wool hat with a bobble on top.").andExpect(status().isNotFound());
    }

    @Test
    void withdrawingAnApprovedClaimPutsTheItemBackAndOnlyTheNewestPickupCodeWorks() throws Exception {
        Claimant sam = accounts.newClaimant();
        String item = addItem("{\"category\": \"OTHER\", \"name\": \"Flask\", \"dateFound\": \"2026-12-02\"}");
        String claimId = JsonPath.read(claim(sam, item, "Silver flask with a dent near the lid.")
                .andReturn().getResponse().getContentAsString(), "$.id");
        decide(claimId, "approve", "{\"version\": 0}").andExpect(status().isOk());

        String first = pickupCode(sam, claimId);
        String second = pickupCode(sam, claimId);
        pickup(first, true).andExpect(status().isNotFound());

        Claimant alex = accounts.newClaimant();
        mvc.perform(post(box + "/claims/" + claimId + "/withdraw").header("Authorization", alex.bearer()))
                .andExpect(status().isNotFound());
        mvc.perform(post(box + "/claims/" + claimId + "/withdraw").header("Authorization", sam.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WITHDRAWN"));
        mvc.perform(get(owner.base() + "/items/" + item).header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.status").value("HELD"));
        pickup(second, true).andExpect(status().isNotFound());
    }

    @Test
    void theNightlyJobExpiresUncollectedClaimsAndForgetsOldAnswers() throws Exception {
        Claimant sam = accounts.newClaimant();
        String item = addItem("{\"category\": \"OTHER\", \"name\": \"Lunchbox\", \"dateFound\": \"2026-12-02\"}");
        String claimId = JsonPath.read(claim(sam, item, "Blue lunchbox with my initials S.K. on it.")
                .andReturn().getResponse().getContentAsString(), "$.id");
        decide(claimId, "approve", "{\"version\": 0}").andExpect(status().isOk());

        // Pretend a week has passed.
        jdbc.update("UPDATE claims SET pickup_by = now() - interval '1 hour' WHERE id = ?", UUID.fromString(claimId));
        claimsJob.run();
        mvc.perform(get(owner.base() + "/claims/" + claimId).header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.status").value("EXPIRED"))
                .andExpect(jsonPath("$.item.status").value("HELD"))
                .andExpect(jsonPath("$.fullName").value("Sam Example"));
        assertThat(emails.lastTo(sam.email()).subject()).startsWith("Your pickup time ran out");

        // Pretend 91 days have passed.
        jdbc.update("UPDATE claims SET closed_at = now() - interval '91 days' WHERE id = ?", UUID.fromString(claimId));
        claimsJob.run();
        mvc.perform(get(owner.base() + "/claims/" + claimId).header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$.status").value("EXPIRED"))
                .andExpect(jsonPath("$.fullName").doesNotExist())
                .andExpect(jsonPath("$.description").doesNotExist());
    }

    @Test
    void atMostThreeOpenClaimsAndAPauseAfterTwoRejections() throws Exception {
        Claimant sam = accounts.newClaimant();
        String[] ids = new String[4];
        for (int i = 0; i < 4; i++) {
            String item = addItem("{\"category\": \"OTHER\", \"name\": \"Thing " + i
                    + "\", \"dateFound\": \"2026-12-02\"}");
            ResultActions result = claim(sam, item, "It is mine, it has my name written on it.");
            if (i < 3) {
                ids[i] = JsonPath.read(result.andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString(), "$.id");
            } else {
                result.andExpect(status().isConflict());     // a 4th open claim
                ids[3] = item;
            }
        }
        decide(ids[0], "reject", "{\"version\": 0, \"reason\": \"Not yours.\"}").andExpect(status().isOk());
        decide(ids[1], "reject", "{\"version\": 0, \"reason\": \"Not yours.\"}").andExpect(status().isOk());

        // Only one claim is open now, but two rejections mean a pause.
        claim(sam, ids[3], "It is mine, it has my name written on it.")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }

    // ---- helpers ----

    private String addItem(String json) throws Exception {
        return JsonPath.read(mvc.perform(post(owner.base() + "/items").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions claim(Claimant claimant, String itemId, String description) throws Exception {
        return mvc.perform(post(box + "/items/" + itemId + "/claims").header("Authorization", claimant.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\": \"Sam Example\", \"description\": \"" + description + "\"}"));
    }

    private ResultActions decide(String claimId, String decision, String json) throws Exception {
        return mvc.perform(post(owner.base() + "/claims/" + claimId + "/" + decision)
                .header("Authorization", owner.bearer()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String pickupCode(Claimant claimant, String claimId) throws Exception {
        return JsonPath.read(mvc.perform(post(box + "/claims/" + claimId + "/pickup-code")
                        .header("Authorization", claimant.bearer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.code");
    }

    private ResultActions pickup(String code, boolean idChecked) throws Exception {
        return mvc.perform(post(owner.base() + "/pickups").header("Authorization", owner.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"" + code + "\", \"idChecked\": " + idChecked + "}"));
    }
}
