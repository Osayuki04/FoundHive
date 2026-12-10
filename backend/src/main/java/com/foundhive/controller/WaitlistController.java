package com.foundhive.controller;

import com.foundhive.dto.WaitlistRequest;
import com.foundhive.service.WaitlistService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST /api/v1/public/waitlist: the website's "Join the waitlist" form. No login needed.
 * Answers 204 No Content whether or not the email was already on the list.
 */
@RestController
public class WaitlistController {

    private final WaitlistService waitlist;

    public WaitlistController(WaitlistService waitlist) {
        this.waitlist = waitlist;
    }

    @PostMapping("/api/v1/public/waitlist")
    public ResponseEntity<Void> join(@Valid @RequestBody WaitlistRequest request) {
        waitlist.join(request);
        return ResponseEntity.noContent().build();
    }
}
