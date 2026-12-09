package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.push.PushMessage;
import com.foundhive.repository.PushTokenRepository;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.RecordingPushSender;
import com.foundhive.support.TestAccounts;
import com.foundhive.support.TestAccounts.Account;
import com.foundhive.support.TestAccounts.Claimant;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Lesson 18: phones register for notifications, and the right phone hears about the right thing.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PushApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private RecordingPushSender pushes;

    @Autowired
    private PushTokenRepository pushTokens;

    private TestAccounts accounts;
    private Account owner;
    private String box;

    @BeforeEach
    void createInstitution() throws Exception {
        accounts = new TestAccounts(mvc, emails);
        owner = accounts.newOwner("push");
        String body = mvc.perform(get(owner.base()).header("Authorization", owner.bearer()))
                .andReturn().getResponse().getContentAsString();
        box = "/api/v1/public/boxes/" + JsonPath.read(body, "$.publicCode");
    }

    @Test
    void staffHearAboutNewClaimsAndClaimantsHearTheAnswer() throws Exception {
        String staffPhone = newToken();
        String samPhone = newToken();
        register(owner.bearer(), staffPhone).andExpect(status().isNoContent());
        Claimant sam = accounts.newClaimant();
        register(sam.bearer(), samPhone).andExpect(status().isNoContent());

        String item = addItem();
        String claimId = JsonPath.read(mvc.perform(post(box + "/items/" + item + "/claims")
                        .header("Authorization", sam.bearer()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\": \"Sam Example\", \"description\": \"My blue scarf with a hole in it.\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");

        List<PushMessage> toStaff = pushes.sentTo(staffPhone);
        assertThat(toStaff).hasSize(1);
        assertThat(toStaff.getFirst().title()).isEqualTo("New claim");
        assertThat(toStaff.getFirst().data()).containsEntry("screen", "staff-claim").containsEntry("claimId", claimId);

        mvc.perform(post(owner.base() + "/claims/" + claimId + "/approve").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\": 0}"))
                .andExpect(status().isOk());
        List<PushMessage> toSam = pushes.sentTo(samPhone);
        assertThat(toSam).hasSize(1);
        assertThat(toSam.getFirst().title()).isEqualTo("Your claim was approved");
        assertThat(toSam.getFirst().data()).containsEntry("screen", "me");
    }

    @Test
    void aPhoneThatDeletedTheAppIsForgotten() throws Exception {
        String phone = newToken();
        register(owner.bearer(), phone).andExpect(status().isNoContent());
        pushes.uninstall(phone);

        Claimant sam = accounts.newClaimant();
        mvc.perform(post(box + "/items/" + addItem() + "/claims").header("Authorization", sam.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\": \"Sam Example\", \"description\": \"My blue scarf with a hole in it.\"}"))
                .andExpect(status().isCreated());

        assertThat(pushes.sentTo(phone)).hasSize(1);
        assertThat(pushTokens.findByToken(phone)).isEmpty();
    }

    @Test
    void onlyRealExpoTokensAndOnlyWithALogin() throws Exception {
        register(owner.bearer(), "not-a-push-token").andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/me/push-tokens").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\": \"" + newToken() + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loggingOutForgetsThePhoneButNobodyElseCanRemoveIt() throws Exception {
        String phone = newToken();
        register(owner.bearer(), phone).andExpect(status().isNoContent());

        Claimant stranger = accounts.newClaimant();
        remove(stranger.bearer(), phone).andExpect(status().isNoContent());
        assertThat(pushTokens.findByToken(phone)).isPresent();

        remove(owner.bearer(), phone).andExpect(status().isNoContent());
        assertThat(pushTokens.findByToken(phone)).isEmpty();
    }

    private static String newToken() {
        return "ExponentPushToken[" + UUID.randomUUID().toString().replace("-", "").substring(0, 22) + "]";
    }

    private ResultActions register(String bearer, String token) throws Exception {
        return mvc.perform(post("/api/v1/me/push-tokens").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"token\": \"" + token + "\"}"));
    }

    private ResultActions remove(String bearer, String token) throws Exception {
        return mvc.perform(post("/api/v1/me/push-tokens/remove").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"token\": \"" + token + "\"}"));
    }

    private String addItem() throws Exception {
        return JsonPath.read(mvc.perform(post(owner.base() + "/items").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"CLOTHING\", \"name\": \"Blue scarf\", \"dateFound\": \"2026-12-02\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }
}
