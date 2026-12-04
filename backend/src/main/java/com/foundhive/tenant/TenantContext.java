package com.foundhive.tenant;

import java.util.UUID;

/**
 * Remembers which institution the current request is working for.
 *
 * <p>Think of it as a name badge the request wears while it is inside the app. {@link TenantInterceptor}
 * pins the badge on when a request arrives and takes it off when the answer has been sent.
 *
 * <p>It uses a {@link ThreadLocal}: a box where each thread (each request being handled) sees only its
 * own value, so two requests for two institutions at the same moment never mix up their badges.
 */
public final class TenantContext {

    /**
     * Used when no institution is set. No institution has this id, so a query made without a badge
     * finds nothing instead of finding everything.
     */
    public static final UUID NO_TENANT = new UUID(0, 0);

    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(UUID institutionId) {
        CURRENT.set(institutionId);
    }

    /**
     * @return the current institution's id, or {@link #NO_TENANT} if none is set
     */
    public static UUID get() {
        UUID id = CURRENT.get();
        return id == null ? NO_TENANT : id;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
