package com.foundhive.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Lesson 13: applies one limit, per IP address, to the addresses it's registered for in
 * {@link RateLimitWebConfig}. It runs before the controller, so a blocked request costs us almost nothing.
 *
 * <p>{@code getRemoteAddr()} is the address that connected to us. Behind a load balancer (lesson 20)
 * that's the load balancer, so we'll switch on Spring's "forwarded headers" support there, and trust
 * the X-Forwarded-For header only from it. Trusting that header from anyone would let an attacker
 * pretend to be a new IP on every request.
 */
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimiter rateLimiter;
    private final String limitName;
    private final String method;

    /**
     * @param method only count requests with this HTTP method, like "POST"
     */
    public RateLimitInterceptor(RateLimiter rateLimiter, String limitName, String method) {
        this.rateLimiter = rateLimiter;
        this.limitName = limitName;
        this.method = method;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (method.equalsIgnoreCase(request.getMethod())) {
            rateLimiter.check(limitName, request.getRemoteAddr());
        }
        return true;
    }
}
