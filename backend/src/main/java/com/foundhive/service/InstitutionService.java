package com.foundhive.service;

import com.foundhive.dto.CreateInstitutionRequest;
import com.foundhive.dto.InstitutionResponse;
import com.foundhive.exception.ConflictException;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Institution;
import com.foundhive.repository.InstitutionRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstitutionService {

    private final InstitutionRepository institutions;

    public InstitutionService(InstitutionRepository institutions) {
        this.institutions = institutions;
    }

    /**
     * Creates an institution. Lesson 5 replaces this with a proper sign-up that also creates
     * the owner's account.
     *
     * @throws ConflictException if the short name is already taken
     */
    @Transactional
    public InstitutionResponse create(CreateInstitutionRequest request) {
        if (institutions.existsBySlug(request.slug())) {
            throw new ConflictException("The short name '" + request.slug() + "' is already taken");
        }
        try {
            Institution saved = institutions.saveAndFlush(new Institution(request.name(), request.slug()));
            return InstitutionResponse.from(saved);
        } catch (DataIntegrityViolationException e) {
            // Two people asked for the same short name at the same moment. The UNIQUE rule in the
            // database stopped the second one, which is why we keep that rule even with the check above.
            throw new ConflictException("The short name '" + request.slug() + "' is already taken");
        }
    }

    @Transactional(readOnly = true)
    public InstitutionResponse getBySlug(String slug) {
        return institutions.findBySlug(slug)
                .map(InstitutionResponse::from)
                .orElseThrow(() -> new NotFoundException("Institution not found"));
    }
}
