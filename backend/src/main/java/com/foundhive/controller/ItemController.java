package com.foundhive.controller;

import java.net.URI;
import java.util.UUID;

import com.foundhive.dto.ClaimItemRequest;
import com.foundhive.dto.CreateItemRequest;
import com.foundhive.dto.ItemResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.model.ItemStatus;
import com.foundhive.service.ItemService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * The web addresses for items. Its only jobs: read the request, call the service, send the answer.
 * No rules live here.
 *
 * <p>Every address starts with {@code /api/v1/institutions/{slug}/items}: the items of one
 * institution's box. Lesson 4 explains the {@code {slug}} part.
 */
@RestController
@RequestMapping("/api/v1/institutions/{slug}/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    /**
     * GET .../items?status=HELD&page=0&size=20
     */
    @GetMapping
    public PageResponse<ItemResponse> list(
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return itemService.list(status, page, size);
    }

    /**
     * GET .../items/{id}
     */
    @GetMapping("/{id}")
    public ItemResponse get(@PathVariable UUID id) {
        return itemService.get(id);
    }

    /**
     * POST .../items with a JSON body. Answers 201 Created, with the new item's address in the
     * Location header.
     */
    @PostMapping
    public ResponseEntity<ItemResponse> create(@Valid @RequestBody CreateItemRequest request) {
        ItemResponse created = itemService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /**
     * POST .../items/{id}/claim with {"version": 0}
     */
    @PostMapping("/{id}/claim")
    public ItemResponse claim(@PathVariable UUID id, @Valid @RequestBody ClaimItemRequest request) {
        return itemService.claim(id, request.version());
    }
}
