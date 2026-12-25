package com.foundhive.controller;

import java.util.regex.Pattern;

import com.foundhive.exception.NotFoundException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * The short link inside the QR code, {@code /b/{code}}.
 *
 * <p>FoundHive lives in the app, so this is a tiny page that opens the app at this box
 * ({@code foundhive://box/{code}}), and tells people without the app to install it first. A phone
 * camera opens this page; the app's own scanner reads the code straight out of the link instead.
 */
@RestController
public class BoxLinkController {

    /** The same letters as SecureTokens.newShortCode: no 0, 1, O, o, I or l. Nothing else gets in the page. */
    private static final Pattern CODE = Pattern.compile("[2-9a-km-zA-HJ-NP-Z]{10}");

    private static final String PAGE = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Open in FoundHive</title>
            <style>
              body { margin: 0; min-height: 100vh; display: grid; place-items: center; background: #d3ebf8;
                     font-family: Inter, system-ui, -apple-system, sans-serif; color: #08090c; }
              main { max-width: 360px; padding: 32px 24px; text-align: center; }
              h1 { font-size: 28px; margin: 0 0 8px; color: #0b3d91; }
              p { margin: 0 0 24px; color: #3b4a63; line-height: 1.5; }
              a.open { display: block; padding: 16px; border-radius: 999px; background: #0b3d91; color: #fff;
                       font-weight: 700; text-decoration: none; }
              small { display: block; margin-top: 24px; color: #3b4a63; }
            </style>
            </head>
            <body>
            <main>
              <h1>Lost something?</h1>
              <p>Open FoundHive to see what's been handed in here.</p>
              <a class="open" href="foundhive://box/%1$s">Open in the app</a>
              <small>No app yet? Get FoundHive from the App Store or Google Play, then scan this code again.
              Box code: %1$s</small>
            </main>
            </body>
            </html>
            """;

    @GetMapping("/b/{code}")
    public ResponseEntity<String> open(@PathVariable String code) {
        if (!CODE.matcher(code).matches()) {
            throw new NotFoundException("Box not found");
        }
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(PAGE.formatted(code));
    }
}
