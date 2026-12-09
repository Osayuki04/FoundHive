package com.foundhive.controller;

import com.foundhive.dto.MyDataResponse;
import com.foundhive.service.ClaimantDataService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lesson 21: a member of the public's privacy controls.
 */
@RestController
@RequestMapping("/api/v1/public/me")
public class MyDataController {

    private final ClaimantDataService data;

    public MyDataController(ClaimantDataService data) {
        this.data = data;
    }

    /** GET /api/v1/public/me/data: everything we hold about me. */
    @GetMapping("/data")
    public MyDataResponse myData() {
        return data.export();
    }

    /** DELETE /api/v1/public/me: delete my account. 204 No Content. */
    @DeleteMapping
    public ResponseEntity<Void> deleteMe() {
        data.deleteMe();
        return ResponseEntity.noContent().build();
    }
}
