package com.foundhive.service;

import java.util.Locale;

import com.foundhive.dto.WaitlistRequest;
import com.foundhive.model.WaitlistSignup;
import com.foundhive.repository.WaitlistRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Adds people to the waitlist. Joining twice is fine and changes nothing, and the answer is the same
 * either way, so the form can't be used to find out whose email is already on the list.
 */
@Service
public class WaitlistService {

    private final WaitlistRepository waitlist;

    public WaitlistService(WaitlistRepository waitlist) {
        this.waitlist = waitlist;
    }

    public void join(WaitlistRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (waitlist.existsByEmail(email)) {
            return;
        }
        try {
            waitlist.saveAndFlush(new WaitlistSignup(email, request.name().trim(),
                    request.institutionName().trim(), request.institutionKind()));
        } catch (DataIntegrityViolationException sameEmailAtTheSameMoment) {
            // Two clicks raced each other and the other one won. They're on the list.
        }
    }
}
