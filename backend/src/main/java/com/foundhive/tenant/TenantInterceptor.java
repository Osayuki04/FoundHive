package com.foundhive.tenant;

import java.util.Map;

import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Institution;
import com.foundhive.repository.InstitutionRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Runs before and after every request to {@code /api/v1/institutions/{slug}/...}.
 *
 * <p>Before: looks up the institution from the {@code {slug}} in the address and pins its id on the
 * request ({@link TenantContext}). An unknown slug is answered with 404 before any controller runs.
 *
 * <p>After: takes the badge off again, so the next request handled by this thread starts clean.
 */
@Component
public class TenantInterceptor implements HandlerInterceptor {

    private final InstitutionRepository institutions;

    public TenantInterceptor(InstitutionRepository institutions) {
        this.institutions = institutions;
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
        TenantContext.set(institution.getId());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception ex) {
        TenantContext.clear();
    }
}
