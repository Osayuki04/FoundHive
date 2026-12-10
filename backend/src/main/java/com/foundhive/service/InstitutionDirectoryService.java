package com.foundhive.service;

import com.foundhive.dto.PageResponse;
import com.foundhive.dto.PublicInstitutionResponse;
import com.foundhive.repository.InstitutionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The public list of institutions, so people can find a box without its poster: scroll through
 * them, or search by name.
 *
 * <p>Only institutions whose owner confirmed their email are listed, so half-finished sign-ups
 * never show up.
 */
@Service
public class InstitutionDirectoryService {

    private final InstitutionRepository institutions;

    public InstitutionDirectoryService(InstitutionRepository institutions) {
        this.institutions = institutions;
    }

    /**
     * @param words part of the name, like "library" (or nothing for all of them)
     */
    @Transactional(readOnly = true)
    public PageResponse<PublicInstitutionResponse> search(String words, int page, int size) {
        return PageResponse.from(
                institutions.directory(PublicBoxService.likePattern(words), PageRequest.of(page, size)),
                row -> new PublicInstitutionResponse(row.getName(), row.getPublicCode(), row.getItemsInTheBox()));
    }
}
