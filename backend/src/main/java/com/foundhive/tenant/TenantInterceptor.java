package com.foundhive.tenant;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Institution;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Runs before and after every request to {@code /api/v1/institutions/{slug}/...}.
 *
 * <p>Before: looks up the institution from the {@code {slug}} in the address, and checks that it is
 * the logged-in person's own institution (written inside their access token, lesson 6). Then it pins
 * the institution's id on the request ({@link TenantContext}).
 *
 * <p>An unknown slug and <b>someone else's</b> institution get the same answer: 404. A gym member of
 * staff can't even find out whether "wlv-library" exists.
 *
 * <p>After: takes the badge off again, so the next request handled by this thread starts clean.
 */
@Component
public class TenantInterceptor implements HandlerInterceptor {

    private final InstitutionRepository institutions;
    private final CurrentUser currentUser;

    public TenantInterceptor(InstitutionRepository institutions, CurrentUser currentUser) {
        this.institutions = institutions;
        this.currentUser = currentUser;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        @SuppressWarnings("unchecked")
        Map<String, String> pathVariables =
                (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        String slug = pathVariables == null ? null : pathVariables.get("slug");
        if (slug == null) {
            return true;
        }
        Institution institution = institutions.findBySlug(slug)
                .orElseThrow(() -> new NotFoundException("Institution not found"));
        Optional<UUID> yourInstitution = currentUser.institutionIdIfLoggedIn();
        if (yourInstitution.isEmpty() || !yourInstitution.get().equals(institution.getId())) {
            // Fail closed: if we can't prove it's yours, it doesn't exist for you.
            throw new NotFoundException("Institution not found");
        }
        TenantContext.set(institution.getId());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception ex) {
        TenantContext.clear();
    }
}
