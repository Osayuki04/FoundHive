package com.foundhive.config;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Lesson 19: gives every request a name tag (a request id), and writes it on every log line made
 * while answering it.
 *
 * <p>With 50 people using the app at once, the log is 50 conversations shuffled together. Filter the
 * log by one id and you get one conversation back, in order. The id is also sent back in the
 * {@code X-Request-Id} header, so someone reporting a problem can quote it.
 *
 * <p>MDC ("mapped diagnostic context") is a little notebook the logging library reads from: whatever
 * we put in it appears in the logs until we take it out.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    /** We accept an id from Caddy (lesson 20), but only a sensible one: never paste raw input into logs. */
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9-]{8,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String given = request.getHeader(HEADER);
        String id = given != null && SAFE_ID.matcher(given).matches() ? given : UUID.randomUUID().toString();
        MDC.put(MDC_KEY, id);
        response.setHeader(HEADER, id);
        try {
            chain.doFilter(request, response);
        } finally {
            // The thread goes back to a pool and answers someone else next: wipe the notebook.
            MDC.remove(MDC_KEY);
        }
    }
}
