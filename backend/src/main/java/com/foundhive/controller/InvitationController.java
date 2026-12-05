package com.foundhive.controller;

import java.util.List;

import com.foundhive.dto.AcceptInvitationRequest;
import com.foundhive.dto.InvitationResponse;
import com.foundhive.dto.InviteStaffRequest;
import com.foundhive.dto.MessageResponse;
import com.foundhive.service.InvitationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Inviting staff (owners only), and accepting an invitation (open to everyone with a code).
 */
@RestController
public class InvitationController {

    private final InvitationService invitationService;

    public InvitationController(InvitationService invitationService) {
        this.invitationService = invitationService;
    }

    @PostMapping("/api/v1/institutions/{slug}/invitations")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<InvitationResponse> invite(@Valid @RequestBody InviteStaffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invitationService.invite(request.email(), request.role()));
    }

    @GetMapping("/api/v1/institutions/{slug}/invitations")
    @PreAuthorize("hasRole('OWNER')")
    public List<InvitationResponse> list() {
        return invitationService.list();
    }

    /** No login needed: the code from the email is the proof. */
    @PostMapping("/api/v1/invitations/accept")
    public ResponseEntity<MessageResponse> accept(@Valid @RequestBody AcceptInvitationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invitationService.accept(request));
    }
}
