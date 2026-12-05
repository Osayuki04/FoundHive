package com.foundhive.service;

import java.util.List;
import java.util.UUID;

import com.foundhive.dto.CreateDeskRequest;
import com.foundhive.dto.DeskResponse;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Desk;
import com.foundhive.repository.DeskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The rules for collection desks. Like {@link ItemService}, it never mentions the institution:
 * the tenant set by the interceptor decides which institution's desks we see and create.
 */
@Service
public class DeskService {

    private final DeskRepository desks;

    public DeskService(DeskRepository desks) {
        this.desks = desks;
    }

    /**
     * Adds a desk to the current institution.
     */
    @Transactional
    public DeskResponse create(CreateDeskRequest request) {
        Desk saved = desks.save(new Desk(request.name().strip(), blankToNull(request.openingHours())));
        return DeskResponse.from(saved);
    }

    /**
     * All desks of the current institution, A to Z.
     */
    @Transactional(readOnly = true)
    public List<DeskResponse> list() {
        return desks.findAllByOrderByNameAsc().stream().map(DeskResponse::from).toList();
    }

    /**
     * Finds one desk, or throws {@link NotFoundException} (which becomes 404). A desk from another
     * institution is not found either, so nobody can learn that it exists.
     */
    @Transactional(readOnly = true)
    public DeskResponse get(UUID id) {
        return desks.findById(id)
                .map(DeskResponse::from)
                .orElseThrow(() -> new NotFoundException("Desk not found"));
    }

    /** Opening hours are optional: store "" or "   " as no value, not as empty text. */
    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
