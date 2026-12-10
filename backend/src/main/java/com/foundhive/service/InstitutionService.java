package com.foundhive.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

import com.foundhive.config.PublicBoxProperties;
import com.foundhive.dto.InstitutionResponse;
import com.foundhive.event.InstitutionRenamed;
import com.foundhive.event.PublicCodeChanged;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Institution;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The current institution's own settings. New institutions are made by {@link SignupService}.
 */
@Service
public class InstitutionService {

    private final InstitutionRepository institutions;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;
    private final PublicBoxProperties publicBox;
    private final QrCodes qrCodes;
    private final PosterMaker posterMaker;

    public InstitutionService(InstitutionRepository institutions, CurrentUser currentUser,
            ApplicationEventPublisher events, PublicBoxProperties publicBox, QrCodes qrCodes,
            PosterMaker posterMaker) {
        this.institutions = institutions;
        this.currentUser = currentUser;
        this.events = events;
        this.publicBox = publicBox;
        this.qrCodes = qrCodes;
        this.posterMaker = posterMaker;
    }

    @Transactional(readOnly = true)
    public InstitutionResponse getCurrent() {
        return toResponse(current());
    }

    @Transactional
    public InstitutionResponse rename(String newName) {
        Institution institution = current();
        String oldName = institution.getName();
        institution.rename(newName.strip());
        events.publishEvent(new InstitutionRenamed(institution.getId(), currentUser.id(), oldName,
                institution.getName()));
        return toResponse(institution);
    }

    /** Lesson 10: the QR code on its own, for staff to put on their own posters or website. */
    @Transactional(readOnly = true)
    public byte[] qrCode(int size) {
        return toPng(qrCodes.draw(boxLink(current()), size));
    }

    /** Lesson 10: a ready-to-print A4 poster. */
    @Transactional(readOnly = true)
    public byte[] poster() {
        Institution institution = current();
        return toPng(posterMaker.draw(institution.getName(), boxLink(institution)));
    }

    /** Saves a picture as PNG bytes, ready to send. PNG keeps the QR code's edges perfectly sharp. */
    private static byte[] toPng(BufferedImage image) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save the picture", e);
        }
        return bytes.toByteArray();
    }

    /** Lesson 10: a new QR code. Every poster printed before stops working. */
    @Transactional
    public InstitutionResponse changePublicCode() {
        Institution institution = current();
        institution.changePublicCode();
        events.publishEvent(new PublicCodeChanged(institution.getId(), currentUser.id()));
        return toResponse(institution);
    }

    private InstitutionResponse toResponse(Institution institution) {
        return InstitutionResponse.from(institution, boxLink(institution));
    }

    private String boxLink(Institution institution) {
        return publicBox.linkFor(institution.getPublicCode());
    }

    private Institution current() {
        return institutions.findById(TenantContext.get())
                .orElseThrow(() -> new NotFoundException("Institution not found"));
    }
}
