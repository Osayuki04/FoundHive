package com.foundhive.service;

import com.foundhive.dto.InstitutionResponse;
import com.foundhive.event.InstitutionRenamed;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Institution;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The current institution's own settings. New institutions are made by {@link SignupService}.
 */
@Service
public class InstitutionService {

    private final InstitutionRepository institutions;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;

    public InstitutionService(InstitutionRepository institutions, CurrentUser currentUser,
            ApplicationEventPublisher events) {
        this.institutions = institutions;
        this.currentUser = currentUser;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public InstitutionResponse getCurrent() {
        return InstitutionResponse.from(current());
    }

    @Transactional
    public InstitutionResponse rename(String newName) {
        Institution institution = current();
        String oldName = institution.getName();
        institution.rename(newName.strip());
        events.publishEvent(new InstitutionRenamed(institution.getId(), currentUser.id(), oldName,
                institution.getName()));
        return InstitutionResponse.from(institution);
    }

    private Institution current() {
        return institutions.findById(TenantContext.get())
                .orElseThrow(() -> new NotFoundException("Institution not found"));
    }
}
