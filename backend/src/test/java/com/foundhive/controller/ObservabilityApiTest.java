package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts;
import com.foundhive.support.TestAccounts.Account;
import com.foundhive.support.TestAccounts.Claimant;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Lesson 19: can we see what the app is doing, and is it doing it efficiently?
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ObservabilityApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void everyAnswerHasARequestIdAndWeKeepASensibleOne() throws Exception {
        mvc.perform(get("/api/v1/status"))
                .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f-]{36}")));
        mvc.perform(get("/api/v1/status").header("X-Request-Id", "caddy-1234abcd"))
                .andExpect(header().string("X-Request-Id", "caddy-1234abcd"));
        // Rubbish (or an attempt to write fake lines into our logs) is replaced.
        mvc.perform(get("/api/v1/status").header("X-Request-Id", "evil\nFAKE LOG LINE"))
                .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f-]{36}")));
    }

    @Test
    void prometheusCanReadTheNumbers() throws Exception {
        Account owner = new TestAccounts(mvc, emails).newOwner("metrics");
        addItem(owner, "Red scarf");

        mvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("foundhive_items_added_total")))
                .andExpect(content().string(containsString("http_server_requests_seconds_bucket")));
    }

    @Test
    void theHealthChecksForTheServerWork() throws Exception {
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    /**
     * The N+1 guard dog: listing 6 claims must take as many database queries as listing 1. If someone
     * goes back to looking things up claim by claim, the counts differ and this fails.
     */
    @Test
    void theClaimListTakesTheSameNumberOfQueriesHoweverLongItIs() throws Exception {
        TestAccounts accounts = new TestAccounts(mvc, emails);
        Account owner = accounts.newOwner("queries");
        String box = "/api/v1/public/boxes/" + JsonPath.read(mvc.perform(get(owner.base())
                .header("Authorization", owner.bearer())).andReturn().getResponse().getContentAsString(), "$.publicCode");

        claimSomething(accounts, owner, box);
        long forOne = queriesToListClaims(owner);
        for (int i = 0; i < 5; i++) {
            claimSomething(accounts, owner, box);
        }
        long forSix = queriesToListClaims(owner);

        assertThat(forSix).isEqualTo(forOne);
    }

    private long queriesToListClaims(Account owner) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        mvc.perform(get(owner.base() + "/claims").header("Authorization", owner.bearer())).andExpect(status().isOk());
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return count;
    }

    private void claimSomething(TestAccounts accounts, Account owner, String box) throws Exception {
        Claimant claimant = accounts.newClaimant();
        String item = addItem(owner, "Umbrella");
        mvc.perform(post(box + "/items/" + item + "/claims").header("Authorization", claimant.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\": \"Sam Example\", \"description\": \"Black with a wooden handle.\"}"))
                .andExpect(status().isCreated());
    }

    private String addItem(Account owner, String name) throws Exception {
        return JsonPath.read(mvc.perform(post(owner.base() + "/items").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"OTHER\", \"name\": \"" + name + "\", \"dateFound\": \"2026-12-02\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }
}
