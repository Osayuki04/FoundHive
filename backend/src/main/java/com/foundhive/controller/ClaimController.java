package com.foundhive.controller;

import java.util.List;
import java.util.UUID;

import com.foundhive.dto.ClaimRequest;
import com.foundhive.dto.MyClaimResponse;
import com.foundhive.dto.PickupCodeResponse;
import com.foundhive.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Lesson 12: claims, for members of the public. */
@RestController
@RequestMapping("/api/v1/public")
@PreAuthorize("hasRole('CLAIMANT')")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    /** POST /api/v1/public/boxes/{code}/items/{itemId}/claims */
    @PostMapping("/boxes/{code}/items/{itemId}/claims")
    @ResponseStatus(HttpStatus.CREATED)
    public MyClaimResponse submit(@PathVariable UUID itemId, @Valid @RequestBody ClaimRequest request) {
        return claimService.submit(itemId, request);
    }

    /** GET /api/v1/public/me/claims */
    @GetMapping("/me/claims")
    public List<MyClaimResponse> mine() {
        return claimService.mine();
    }

    /** POST /api/v1/public/boxes/{code}/claims/{id}/withdraw */
    @PostMapping("/boxes/{code}/claims/{id}/withdraw")
    public MyClaimResponse withdraw(@PathVariable UUID id) {
        return claimService.withdraw(id);
    }

    /** POST /api/v1/public/boxes/{code}/claims/{id}/pickup-code */
    @PostMapping("/boxes/{code}/claims/{id}/pickup-code")
    public PickupCodeResponse pickupCode(@PathVariable UUID id) {
        return claimService.newPickupCode(id);
    }
}
