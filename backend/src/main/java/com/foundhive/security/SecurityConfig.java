package com.foundhive.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The security guard at the front door. Every request passes through here <b>before</b>
 * {@code TenantInterceptor} and the controllers.
 *
 * <p>The rule is "locked unless listed": only the addresses below are open to everyone. Anything
 * else, including every address we add in the future, needs a valid access token.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ProblemJsonHandlers problems) throws Exception {
        http
                // The mobile app sends a token in a header, not a cookie, so CSRF attacks don't apply.
                .csrf(AbstractHttpConfigurer::disable)
                // Don't remember anyone between requests: every request brings its own token.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/status", "/actuator/health", "/actuator/health/**",
                                "/actuator/info").permitAll()
                        // Lesson 19: Prometheus can't log in. In production this is on port 8081, which only
                        // the servers' private network can reach (lesson 20).
                        .requestMatchers(HttpMethod.GET, "/actuator/prometheus").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/signup").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/verify-email").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/resend-verification", "/api/v1/auth/login",
                                "/api/v1/auth/refresh", "/api/v1/auth/logout", "/api/v1/auth/supabase").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/invitations/accept").permitAll()
                        // Lesson 10: the public box. Reading only (GET): anyone with the QR code can look.
                        .requestMatchers(HttpMethod.GET, "/api/v1/public/boxes/**", "/api/v1/public/institutions", "/b/*").permitAll()
                        // Photos kept in the database: the signed link is the permission (DatabasePhotoStorage).
                        .requestMatchers(HttpMethod.GET, "/api/v1/photos").permitAll()
                        // Lesson 11: members of the public ask for a login code and log in with it.
                        .requestMatchers(HttpMethod.POST, "/api/v1/public/login-code", "/api/v1/public/login",
                                "/api/v1/public/waitlist")
                        .permitAll()
                        // Spring's own error page, so an error answer isn't turned into a 401.
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolesFromToken()))
                        .authenticationEntryPoint(problems))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(problems)
                        .accessDeniedHandler(problems));
        return http.build();
    }

    /**
     * Turns the token's {@code "role": "OWNER"} into the permission {@code ROLE_OWNER}, which is what
     * {@code @PreAuthorize("hasRole('OWNER')")} checks for.
     */
    private static JwtAuthenticationConverter rolesFromToken() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName(AccessTokenIssuer.ROLE_CLAIM);
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
