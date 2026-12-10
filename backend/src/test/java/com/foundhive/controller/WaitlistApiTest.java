package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.model.InstitutionKind;
import com.foundhive.model.WaitlistSignup;
import com.foundhive.repository.WaitlistRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** The website's waitlist form: no login, one row per email, same answer for a repeat. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class WaitlistApiTest {

    private static final String WAITLIST = "/api/v1/public/waitlist";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private WaitlistRepository waitlist;

    private static String form(String email, String kind) {
        return """
                {"name": "  Sam Okafor ", "email": "%s", "institutionName": " Northgate Leisure Centre ",
                 "institutionKind": "%s"}
                """.formatted(email, kind);
    }

    @Test
    void joiningSavesOneTidiedRowAndJoiningAgainChangesNothing() throws Exception {
        String email = "wait-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";

        mvc.perform(post(WAITLIST).contentType(MediaType.APPLICATION_JSON).content(form(email.toUpperCase(), "GYM")))
                .andExpect(status().isNoContent());
        mvc.perform(post(WAITLIST).contentType(MediaType.APPLICATION_JSON).content(form(email, "HOTEL")))
                .andExpect(status().isNoContent());

        assertThat(waitlist.countByEmail(email)).isEqualTo(1);
        WaitlistSignup saved = waitlist.findAll().stream().filter(s -> s.getEmail().equals(email)).findFirst().orElseThrow();
        assertThat(saved.getName()).isEqualTo("Sam Okafor");
        assertThat(saved.getInstitutionName()).isEqualTo("Northgate Leisure Centre");
        assertThat(saved.getInstitutionKind()).isEqualTo(InstitutionKind.GYM);
    }

    @Test
    void aBadEmailIsTurnedAway() throws Exception {
        mvc.perform(post(WAITLIST).contentType(MediaType.APPLICATION_JSON).content(form("not-an-email", "GYM")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anUnknownKindOfPlaceIsTurnedAway() throws Exception {
        mvc.perform(post(WAITLIST).contentType(MediaType.APPLICATION_JSON).content(form("kind@example.com", "SPACESHIP")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingFieldsAreTurnedAway() throws Exception {
        mvc.perform(post(WAITLIST).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
