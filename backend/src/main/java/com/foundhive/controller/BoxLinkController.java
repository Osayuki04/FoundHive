package com.foundhive.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lesson 10: the short link inside the QR code, {@code /b/{code}}.
 *
 * <p>For now it forwards the browser to the box's items (as JSON). Once the mobile app exists
 * (lesson 15), phones with the app will open the app instead, and this address will show a small
 * web page for everyone else.
 */
@RestController
public class BoxLinkController {

    @GetMapping("/b/{code}")
    public ResponseEntity<Void> open(@PathVariable String code) {
        // 302 Found: "what you want is over there". The browser follows it by itself.
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create("/api/v1/public/boxes/" + code + "/items"))
                .build();
    }
}
