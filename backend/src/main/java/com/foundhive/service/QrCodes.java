package com.foundhive.service;

import java.awt.image.BufferedImage;
import java.util.Map;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Component;

/**
 * Lesson 10: turns a link into a QR code picture.
 *
 * <p>A QR code is just a grid of black and white squares that spells out some text. ZXing works
 * out which squares are black (a {@link BitMatrix}: a grid of true/false); we paint them.
 */
@Component
public class QrCodes {

    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;

    /**
     * @param text the text to put inside, usually a link
     * @param size the picture's width and height in pixels
     */
    public BufferedImage draw(String text, int size) {
        Map<EncodeHintType, Object> hints = Map.of(
                // "M" = the code still scans with about 15% of it scratched or covered. Good for paper.
                EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                // The white border scanners need around the code, in squares.
                EncodeHintType.MARGIN, 2);
        BitMatrix grid;
        try {
            grid = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints);
        } catch (WriterException e) {
            throw new IllegalStateException("Could not make a QR code", e);
        }
        BufferedImage image = new BufferedImage(grid.getWidth(), grid.getHeight(), BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                image.setRGB(x, y, grid.get(x, y) ? BLACK : WHITE);
            }
        }
        return image;
    }
}
