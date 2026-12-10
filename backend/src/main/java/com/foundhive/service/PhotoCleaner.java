package com.foundhive.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import com.foundhive.exception.BadRequestException;
import org.springframework.stereotype.Component;

/**
 * Lesson 9: checks an uploaded photo and makes a clean copy of it.
 *
 * <p>We never store the file people send. We read its pixels, draw them onto a new, empty picture,
 * and save that. Like photocopying a letter instead of filing the original: anything hidden in the
 * original file (the GPS location where it was taken, the phone's serial number, or bytes made to
 * attack image software) doesn't come along.
 */
@Component
public class PhotoCleaner {

    /** The longest side of the photos we keep. Plenty for a phone screen. */
    static final int MAX_SIDE = 1600;

    /** About a 40-megapixel camera. Anything bigger is refused before we decode it. */
    private static final long MAX_PIXELS = 40_000_000L;

    /**
     * @param upload the bytes someone sent
     * @return a clean JPEG, at most {@value #MAX_SIDE} pixels on its longest side
     * @throws BadRequestException if it isn't a JPEG or PNG photo we can read
     */
    public byte[] clean(byte[] upload) {
        if (!isJpeg(upload) && !isPng(upload)) {
            throw new BadRequestException("Send a JPEG or PNG photo.");
        }
        BufferedImage original = readSafely(upload);
        BufferedImage resized = resize(original);
        return toJpeg(resized);
    }

    /** JPEG files always start with the bytes FF D8 FF. This is called a "magic number". */
    private static boolean isJpeg(byte[] b) {
        return b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    /** PNG files always start with 89 50 4E 47 ("‰PNG"). */
    private static boolean isPng(byte[] b) {
        return b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
    }

    /**
     * Reads the width and height first (they're in the first few bytes), and only decodes the
     * picture if it's a sensible size. A tiny file can claim to be 100,000 x 100,000 pixels, and
     * decoding that would fill the server's memory: a "decompression bomb".
     */
    private static BufferedImage readSafely(byte[] upload) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(upload))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new BadRequestException("Send a JPEG or PNG photo.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels > MAX_PIXELS) {
                    throw new BadRequestException("This photo is too big. Send one under 40 megapixels.");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof BadRequestException bad) {
                throw bad;
            }
            throw new BadRequestException("We couldn't read this photo. Try another one.");
        }
    }

    private static BufferedImage resize(BufferedImage original) {
        int width = original.getWidth();
        int height = original.getHeight();
        double scale = Math.min(1.0, (double) MAX_SIDE / Math.max(width, height));
        int newWidth = Math.max(1, (int) Math.round(width * scale));
        int newHeight = Math.max(1, (int) Math.round(height * scale));
        // A brand-new, empty picture. TYPE_INT_RGB has no transparency (JPEG can't store it).
        BufferedImage copy = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = copy.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setColor(Color.WHITE);                       // see-through parts of a PNG become white
            g.fillRect(0, 0, newWidth, newHeight);
            g.drawImage(original, 0, 0, newWidth, newHeight, null);
        } finally {
            g.dispose();
        }
        return copy;
    }

    private static byte[] toJpeg(BufferedImage image) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam settings = writer.getDefaultWriteParam();
        settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        settings.setCompressionQuality(0.85f);             // good quality, much smaller file
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(image, null, null), settings);  // null = no extra data at all
        } catch (IOException e) {
            throw new IllegalStateException("Could not save the photo", e);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
