package com.foundhive.controller;

import java.util.UUID;

import com.foundhive.dto.ClaimDetailResponse;
import com.foundhive.dto.ClaimSummaryResponse;
import com.foundhive.dto.DecisionRequest;
import com.foundhive.dto.PageResponse;
import com.foundhive.dto.PickupRequest;
import com.foundhive.model.ClaimStatus;
import com.foundhive.service.ClaimReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Lesson 12: staff review claims and hand items over. Any member of staff can. */
@RestController
@RequestMapping("/api/v1/institutions/{slug}")
public class ClaimReviewController {

    private final ClaimReviewService reviews;

    public ClaimReviewController(ClaimReviewService reviews) {
        this.reviews = reviews;
    }

    /** GET .../claims (open ones) or .../claims?status=REJECTED */
    @GetMapping("/claims")
    public PageResponse<ClaimSummaryResponse> list(
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return reviews.list(status, page, size);
    }

    @GetMapping("/claims/{id}")
    public ClaimDetailResponse get(@PathVariable UUID id) {
        return reviews.get(id);
    }

    @PostMapping("/claims/{id}/approve")
    public ClaimDetailResponse approve(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request) {
        return reviews.approve(id, request);
    }

    @PostMapping("/claims/{id}/reject")
    public ClaimDetailResponse reject(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request) {
        return reviews.reject(id, request);
    }

    /** POST .../pickups {"code": "k7Qm2xT9", "idChecked": true}: hand the item over at the desk. */
    @PostMapping("/pickups")
    public ClaimDetailResponse handOver(@Valid @RequestBody PickupRequest request) {
        return reviews.handOver(request);
    }
}
