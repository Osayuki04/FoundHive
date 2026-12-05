package com.foundhive.controller;

import java.util.List;
import java.util.UUID;

import com.foundhive.dto.ChangeRoleRequest;
import com.foundhive.dto.StaffResponse;
import com.foundhive.service.StaffService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The people who work at an institution. Everyone can see the list; only owners can change it.
 */
@RestController
@RequestMapping("/api/v1/institutions/{slug}/staff")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @GetMapping
    public List<StaffResponse> list() {
        return staffService.list();
    }

    @PutMapping("/{userId}/role")
    @PreAuthorize("hasRole('OWNER')")
    public StaffResponse changeRole(@PathVariable UUID userId, @Valid @RequestBody ChangeRoleRequest request) {
        return staffService.changeRole(userId, request.role());
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<Void> remove(@PathVariable UUID userId) {
        staffService.remove(userId);
        return ResponseEntity.noContent().build();
    }
}
