package com.foundhive.controller;

import java.time.LocalDate;
import java.util.UUID;

import com.foundhive.dto.PageResponse;
import com.foundhive.dto.PublicBoxResponse;
import com.foundhive.dto.PublicItemResponse;
import com.foundhive.model.ItemCategory;
import com.foundhive.service.PublicBoxService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lesson 10: the public box. No login needed: the {@code {code}} from the QR code is enough to look.
 *
 * <p>{@code {code}} is read by {@code PublicBoxInterceptor}, which pins the institution, so this class
 * never touches it.
 */
@RestController
@RequestMapping("/api/v1/public/boxes/{code}")
public class PublicBoxController {

    private final PublicBoxService publicBoxService;

    public PublicBoxController(PublicBoxService publicBoxService) {
        this.publicBoxService = publicBoxService;
    }

    /** GET /api/v1/public/boxes/{code} */
    @GetMapping
    public PublicBoxResponse box() {
        return publicBoxService.box();
    }

    /** GET /api/v1/public/boxes/{code}/items?q=umbrella&category=OTHER&page=0 */
    @GetMapping("/items")
    public PageResponse<PublicItemResponse> search(
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) ItemCategory category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @Size(max = 100) String place,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return publicBoxService.search(q, category, from, place, page, size);
    }

    /** GET /api/v1/public/boxes/{code}/items/{id} */
    @GetMapping("/items/{id}")
    public PublicItemResponse get(@PathVariable UUID id) {
        return publicBoxService.get(id);
    }
}
