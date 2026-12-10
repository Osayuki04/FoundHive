package com.foundhive.tenant;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Plugs {@link TenantInterceptor} into Spring MVC for every address under one institution.
 */
@Configuration
public class TenantWebConfig implements WebMvcConfigurer {

    private final TenantInterceptor tenantInterceptor;
    private final PublicBoxInterceptor publicBoxInterceptor;

    public TenantWebConfig(TenantInterceptor tenantInterceptor, PublicBoxInterceptor publicBoxInterceptor) {
        this.tenantInterceptor = tenantInterceptor;
        this.publicBoxInterceptor = publicBoxInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tenantInterceptor).addPathPatterns("/api/v1/institutions/*/**");
        // Lesson 10: the public box, picked by the QR code instead of a login.
        registry.addInterceptor(publicBoxInterceptor).addPathPatterns("/api/v1/public/boxes/*/**");
    }
}
