package com.foundhive.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Spring Security answers some requests before they ever reach a controller, so
 * {@code ApiErrorHandler} never sees them. This class makes those answers use the same
 * Problem Details shape as every other error.
 */
@Component
public class ProblemJsonHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    /** No token, a broken token, or an expired one: 401. */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        write(response, 401, "Unauthorized",
                "Log in first: send your access token as \"Authorization: Bearer <token>\". "
                        + "If it has expired, use your refresh token to get a new one.",
                request.getRequestURI());
    }

    /** Logged in, but not allowed: 403. */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        write(response, 403, "Forbidden", "Your role can't do this.", request.getRequestURI());
    }

    private static void write(HttpServletResponse response, int status, String title, String detail,
            String instance) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write("""
                {"type":"about:blank","title":"%s","status":%d,"detail":"%s","instance":"%s"}"""
                .formatted(title, status, detail.replace("\"", "\\\""), instance.replace("\"", "")));
    }
}
