package com.foundhive.service;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import org.springframework.stereotype.Component;

/**
 * Lesson 10: draws a poster for the front desk: a big title, the QR code, and the link written out
 * for people who can't scan.
 *
 * <p>Java can draw pictures by itself ("Java 2D"): you get a {@link Graphics2D} "pen" and draw text,
 * shapes and other pictures on a blank page.
 */
@Component
public class PosterMaker {

    /** A4 paper at 150 dots per inch: 1240 x 1754 pixels. Prints sharply. */
    private static final int WIDTH = 1240;
    private static final int HEIGHT = 1754;

    private final QrCodes qrCodes;

    public PosterMaker(QrCodes qrCodes) {
        this.qrCodes = qrCodes;
    }

    public BufferedImage draw(String institutionName, String link) {
        BufferedImage page = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D pen = page.createGraphics();
        try {
            pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setColor(Color.WHITE);
            pen.fillRect(0, 0, WIDTH, HEIGHT);

            pen.setColor(Color.BLACK);
            centre(pen, "Lost something?", new Font(Font.SANS_SERIF, Font.BOLD, 110), 230);
            centre(pen, institutionName, new Font(Font.SANS_SERIF, Font.PLAIN, 60), 360);

            int qrSize = 900;
            pen.drawImage(qrCodes.draw(link, qrSize), (WIDTH - qrSize) / 2, 450, null);

            centre(pen, "Scan to search the lost property box", new Font(Font.SANS_SERIF, Font.PLAIN, 48), 1450);
            centre(pen, link, new Font(Font.MONOSPACED, Font.BOLD, 40), 1540);
        } finally {
            pen.dispose();
        }
        return page;
    }

    /** Writes one line of text in the middle of the page. Too-long lines are made smaller to fit. */
    private static void centre(Graphics2D pen, String text, Font font, int baselineY) {
        Font fitted = font;
        FontMetrics metrics = pen.getFontMetrics(fitted);
        while (metrics.stringWidth(text) > WIDTH - 120 && fitted.getSize() > 20) {
            fitted = fitted.deriveFont((float) fitted.getSize() - 4);
            metrics = pen.getFontMetrics(fitted);
        }
        pen.setFont(fitted);
        pen.drawString(text, (WIDTH - metrics.stringWidth(text)) / 2, baselineY);
    }
}
