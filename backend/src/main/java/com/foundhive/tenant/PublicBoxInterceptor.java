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
 * Lesson 10: the public's version of {@link TenantInterceptor}, for {@code /api/v1/public/boxes/{code}/...}.
 *
 * <p>Nobody is logged in here, so there is no token to compare against. The QR code's
 * {@code {code}} alone picks the institution. That's safe because these addresses can only
 * <b>read</b>, and only the public part of items (see {@code PublicItemResponse}).
 */
@Component
public class PublicBoxInterceptor implements HandlerInterceptor {

    private final InstitutionRepository institutions;

    public PublicBoxInterceptor(InstitutionRepository institutions) {
        this.institutions = institutions;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        @SuppressWarnings("unchecked")
        Map<String, String> pathVariables =
                (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        String code = pathVariables == null ? null : pathVariables.get("code");
        if (code == null) {
            return true;
        }
        Institution institution = institutions.findByPublicCode(code)
                .orElseThrow(() -> new NotFoundException("This QR code isn't in use any more. Ask at the desk."));
        TenantContext.set(institution.getId());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception ex) {
        TenantContext.clear();
    }
}
