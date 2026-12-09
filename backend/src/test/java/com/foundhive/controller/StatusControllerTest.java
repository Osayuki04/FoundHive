package com.foundhive.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import com.foundhive.config.AppProperties;
import com.foundhive.ratelimit.RateLimiter;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.security.ProblemJsonHandlers;
import com.foundhive.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StatusController.class)
@Import({StatusControllerTest.FixedClockConfig.class, SecurityConfig.class, ProblemJsonHandlers.class})
@TestPropertySource(properties = {"foundhive.app.name=FoundHive", "foundhive.app.version=9.9.9"})
class StatusControllerTest {

    @TestConfiguration
    @EnableConfigurationProperties(AppProperties.class)
    static class FixedClockConfig {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC);
        }
    }

    /**
     * {@code @WebMvcTest} also loads web helpers like {@code TenantInterceptor} (lesson 4), which needs
     * this repository. There's no database in this test, so we hand it a pretend one.
     */
    @MockitoBean
    private InstitutionRepository institutionRepository;

    /** Lesson 6: the interceptor also asks who is logged in, and our security rules need a token checker. */
    @MockitoBean
    private CurrentUser currentUser;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    /** Lesson 13: the rate-limit rules are web helpers too. A pretend limiter lets everything through. */
    @MockitoBean
    private RateLimiter rateLimiter;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void statusReturnsNameVersionAndServerTime() throws Exception {
        mockMvc.perform(get("/api/v1/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("FoundHive"))
                .andExpect(jsonPath("$.version").value("9.9.9"))
                .andExpect(jsonPath("$.serverTime").value("2026-12-03T10:00:00Z"));
    }

    /**
     * Lesson 6: everything is locked unless it's on the open list. An address that doesn't exist is
     * locked too, so a stranger can't even find out which addresses exist.
     */
    @Test
    void unknownPathNeedsALoginFirst() throws Exception {
        mockMvc.perform(get("/api/v1/nothing-here"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
