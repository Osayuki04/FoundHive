package com.foundhive.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.foundhive.dto.CreateDeskRequest;
import com.foundhive.dto.DeskResponse;
import com.foundhive.service.DeskService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * The web addresses for an institution's collection desks.
 *
 * <p>The address contains {@code {slug}}, so {@code TenantInterceptor} runs first: it answers 404 for
 * an unknown institution, and otherwise sets the tenant that {@link DeskService} works in.
 */
@RestController
@RequestMapping("/api/v1/institutions/{slug}/desks")
public class DeskController {

    private final DeskService deskService;

    public DeskController(DeskService deskService) {
        this.deskService = deskService;
    }

    /**
     * GET .../desks
     */
    @GetMapping
    public List<DeskResponse> list() {
        return deskService.list();
    }

    /**
     * GET .../desks/{id}
     */
    @GetMapping("/{id}")
    public DeskResponse get(@PathVariable UUID id) {
        return deskService.get(id);
    }

    /**
     * POST .../desks with a JSON body. Answers 201 Created, with the new desk's address in the
     * Location header.
     */
    @PostMapping
    public ResponseEntity<DeskResponse> create(@Valid @RequestBody CreateDeskRequest request) {
        DeskResponse created = deskService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }
}
