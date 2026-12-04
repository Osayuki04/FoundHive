package com.foundhive.tenant;

import java.util.Map;
import java.util.UUID;

import org.hibernate.cfg.MultiTenancySettings;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

/**
 * Hibernate asks this class "which institution are we working for?" every time it talks to the database.
 *
 * <p>Because {@code Item.institutionId} is marked {@code @TenantId}, Hibernate then:
 * <ul>
 *   <li>fills in {@code institution_id} by itself when an item is saved, and</li>
 *   <li>adds {@code WHERE institution_id = ?} to every query for items, by itself.</li>
 * </ul>
 * Nobody can forget the filter, because nobody has to write it.
 */
@Component
public class TenantIdentifierResolver implements CurrentTenantIdentifierResolver<UUID>, HibernatePropertiesCustomizer {

    @Override
    public UUID resolveCurrentTenantIdentifier() {
        return TenantContext.get();
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }

    /**
     * Tells Hibernate to use this class. Spring Boot calls this while it sets Hibernate up.
     */
    @Override
    public void customize(Map<String, Object> hibernateProperties) {
        hibernateProperties.put(MultiTenancySettings.MULTI_TENANT_IDENTIFIER_RESOLVER, this);
    }
}
