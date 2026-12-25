package com.foundhive.controller;

import java.net.URI;
import java.util.UUID;

import com.foundhive.dto.ChangeItemStatusRequest;
import com.foundhive.dto.CreateItemRequest;
import com.foundhive.dto.ItemResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.dto.UpdateItemRequest;
import com.foundhive.model.ItemStatus;
import com.foundhive.service.ItemService;
import com.foundhive.service.PhotoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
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
    private final PhotoService photoService;

    public ItemController(ItemService itemService, PhotoService photoService) {
        this.itemService = itemService;
        this.photoService = photoService;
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
     * PATCH .../items/{id} with {"version": 0, "privateDetails": "...", "dueDate": "2027-01-31"}
     */
    @PatchMapping("/{id}")
    public ItemResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateItemRequest request) {
        return itemService.update(id, request);
    }

    /**
     * Lesson 9: POST .../items/{id}/photo as a form upload with one file called "photo".
     * Adding a second photo replaces the first.
     */
    @PostMapping(path = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ItemResponse uploadPhoto(@PathVariable UUID id, @RequestParam("photo") MultipartFile photo) {
        return photoService.upload(id, photo);
    }

    /**
     * Lesson 9: DELETE .../items/{id}/photo
     */
    @DeleteMapping("/{id}/photo")
    public ItemResponse removePhoto(@PathVariable UUID id) {
        return itemService.removePhoto(id);
    }

    /**
     * PUT .../items/{id}/status with {"status": "RETURNED", "version": 1, "note": "Owner showed ID"}
     */
    /** GET .../items/{id}/possible-owners: open lost reports that look like this item, best first. */
    @GetMapping("/{id}/possible-owners")
    public java.util.List<com.foundhive.dto.StaffLostReportResponse> possibleOwners(@PathVariable UUID id) {
        return itemService.possibleOwners(id);
    }

    @PutMapping("/{id}/status")
    public ItemResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody ChangeItemStatusRequest request) {
        return itemService.changeStatus(id, request);
    }
}
