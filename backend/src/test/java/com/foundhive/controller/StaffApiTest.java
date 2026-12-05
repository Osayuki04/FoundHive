package com.foundhive.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.model.Role;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts;
import com.foundhive.support.TestAccounts.Account;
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
 * Lessons 6 and 7: roles, inviting staff, changing roles and removing people.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class StaffApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    private TestAccounts accounts;
    private Account owner;

    @BeforeEach
    void setUp() throws Exception {
        accounts = new TestAccounts(mvc, emails);
        owner = accounts.newOwner("staff");
    }

    @Test
    void anInvitedPersonCanJoinAndLogIn() throws Exception {
        Account sam = accounts.newMember(owner, Role.STAFF);

        mvc.perform(get("/api/v1/auth/me").header("Authorization", sam.bearer()))
                .andExpect(jsonPath("$.role").value("STAFF"))
                .andExpect(jsonPath("$.institution.slug").value(owner.slug()));
        mvc.perform(get(owner.base() + "/staff").header("Authorization", sam.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void anInvitationCodeWorksOnlyOnce() throws Exception {
        String email = "once-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        invite(owner, email, "STAFF").andExpect(status().isCreated())
                .andExpect(jsonPath("$.pending").value(true))
                .andExpect(jsonPath("$.token").doesNotExist());
        String code = emails.invitationTokenFor(email);

        accept(code).andExpect(status().isCreated());
        accept(code).andExpect(status().isBadRequest());
    }

    @Test
    void invitingAgainCancelsTheOldCode() throws Exception {
        String email = "again-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        invite(owner, email, "STAFF").andExpect(status().isCreated());
        String oldCode = emails.invitationTokenFor(email);
        invite(owner, email, "STAFF").andExpect(status().isCreated());

        accept(oldCode).andExpect(status().isBadRequest());
        accept(emails.invitationTokenFor(email)).andExpect(status().isCreated());
    }

    /** The role check: staff are logged in and know the institution exists, so the answer is 403. */
    @Test
    void staffCantDoOwnerThings() throws Exception {
        Account sam = accounts.newMember(owner, Role.STAFF);

        invite(sam, "friend@example.com", "STAFF").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Your role can't do this."));
        mvc.perform(patch(owner.base()).header("Authorization", sam.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Hacked\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get(owner.base() + "/audit").header("Authorization", sam.bearer()))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownersCanRenameTheirInstitution() throws Exception {
        mvc.perform(patch(owner.base()).header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"City Library\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("City Library"));
    }

    /** A new role shows up in the next access token, which you get by refreshing. */
    @Test
    void aNewRoleArrivesWithTheNextToken() throws Exception {
        Account sam = accounts.newMember(owner, Role.STAFF);

        changeRole(owner, sam.userId(), "OWNER").andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OWNER"));

        String body = mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + sam.refreshToken() + "\"}"))
                .andReturn().getResponse().getContentAsString();
        String newToken = com.jayway.jsonpath.JsonPath.read(body, "$.accessToken");
        invite(new Account(sam.slug(), sam.email(), sam.userId(), newToken, null), "pal@example.com", "STAFF")
                .andExpect(status().isCreated());
    }

    @Test
    void theLastOwnerCantBeRemovedOrDemoted() throws Exception {
        changeRole(owner, owner.userId(), "STAFF")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("An institution needs at least one owner. Make someone else an owner first."));
        mvc.perform(delete(owner.base() + "/staff/" + owner.userId()).header("Authorization", owner.bearer()))
                .andExpect(status().isConflict());
    }

    @Test
    void aRemovedPersonCantLogInOrRefresh() throws Exception {
        Account sam = accounts.newMember(owner, Role.STAFF);

        mvc.perform(delete(owner.base() + "/staff/" + sam.userId()).header("Authorization", owner.bearer()))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + sam.email() + "\", \"password\": \"" + TestAccounts.PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + sam.refreshToken() + "\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(owner.base() + "/staff").header("Authorization", owner.bearer()))
                .andExpect(jsonPath("$[?(@.email == '" + sam.email() + "')].active").value(false));
    }

    /**
     * Users are filtered by hand, not by Hibernate, so this test matters: the gym's owner uses the
     * library's staff member's id through the gym's address. Not found.
     */
    @Test
    void youCantSeeOrChangeAnotherInstitutionsStaff() throws Exception {
        Account libraryStaff = accounts.newMember(owner, Role.STAFF);
        Account gym = accounts.newOwner("gym");

        mvc.perform(get(gym.base() + "/staff").header("Authorization", gym.bearer()))
                .andExpect(jsonPath("$.length()").value(1));
        changeRole(gym, libraryStaff.userId(), "OWNER").andExpect(status().isNotFound());
        mvc.perform(delete(gym.base() + "/staff/" + libraryStaff.userId()).header("Authorization", gym.bearer()))
                .andExpect(status().isNotFound());
    }

    private ResultActions invite(Account who, String email, String role) throws Exception {
        return mvc.perform(post(who.base() + "/invitations").header("Authorization", who.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"" + email + "\", \"role\": \"" + role + "\"}"));
    }

    private ResultActions accept(String code) throws Exception {
        return mvc.perform(post("/api/v1/invitations/accept").contentType(MediaType.APPLICATION_JSON).content("""
                {"token": "%s", "yourName": "Sam", "password": "%s"}
                """.formatted(code, TestAccounts.PASSWORD)));
    }

    private ResultActions changeRole(Account who, UUID userId, String role) throws Exception {
        return mvc.perform(put(who.base() + "/staff/" + userId + "/role").header("Authorization", who.bearer())
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\": \"" + role + "\"}"));
    }
}
