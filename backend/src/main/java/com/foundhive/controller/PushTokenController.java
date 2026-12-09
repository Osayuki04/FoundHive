package com.foundhive.controller;

import com.foundhive.dto.PushTokenRequest;
import com.foundhive.service.PushTokenService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lesson 18: the app tells us where to send notifications. Anyone logged in (staff or claimant).
 */
@RestController
@RequestMapping("/api/v1/me/push-tokens")
public class PushTokenController {

    private final PushTokenService pushTokens;

    public PushTokenController(PushTokenService pushTokens) {
        this.pushTokens = pushTokens;
    }

    /** POST /api/v1/me/push-tokens {"token": "ExponentPushToken[...]"} answers 204 No Content. */
    @PostMapping
    public ResponseEntity<Void> register(@Valid @RequestBody PushTokenRequest request) {
        pushTokens.register(request.token());
        return ResponseEntity.noContent().build();
    }

    /** POST /api/v1/me/push-tokens/remove: called when someone logs out on this phone. */
    @PostMapping("/remove")
    public ResponseEntity<Void> remove(@Valid @RequestBody PushTokenRequest request) {
        pushTokens.forget(request.token());
        return ResponseEntity.noContent().build();
    }
}
