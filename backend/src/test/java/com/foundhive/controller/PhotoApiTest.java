package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts.Account;
import com.foundhive.support.TestAccounts;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Lesson 9: photos go through the app, get cleaned, land in real S3-style storage (SeaweedFS in
 * Docker), and come back through a temporary link.
 */
@SpringBootTest(properties = "foundhive.storage.kind=s3")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PhotoApiTest {

    private static final HttpClient http = HttpClient.newHttpClient();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    private Account owner;
    private String items;

    @BeforeEach
    void createInstitution() throws Exception {
        owner = new TestAccounts(mvc, emails).newOwner("photo");
        items = owner.base() + "/items";
    }

    @Test
    void aBigPhotoIsShrunkAndItsHiddenLocationIsRemoved() throws Exception {
        String id = add("BAG", "Red backpack");
        byte[] upload = jpegWithHiddenLocation(3000, 2000);
        assertThat(new String(upload, StandardCharsets.ISO_8859_1)).contains("GPS 51.5N");

        String body = mvc.perform(multipart(items + "/" + id + "/photo")
                        .file(new MockMultipartFile("photo", "bag.jpg", "image/jpeg", upload))
                        .header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photoUrl").isNotEmpty())
                .andExpect(jsonPath("$.photoPublic").value(false))
                .andReturn().getResponse().getContentAsString();

        byte[] stored = download(JsonPath.read(body, "$.photoUrl"));
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(stored));
        assertThat(image.getWidth()).isEqualTo(1600);
        assertThat(image.getHeight()).isEqualTo(1067);
        assertThat(new String(stored, StandardCharsets.ISO_8859_1)).doesNotContain("GPS 51.5N").doesNotContain("Exif");
    }

    @Test
    void somethingThatIsNotAPhotoIsRefused() throws Exception {
        String id = add("OTHER", "Notebook");
        mvc.perform(multipart(items + "/" + id + "/photo")
                        .file(new MockMultipartFile("photo", "photo.jpg", "image/jpeg",
                                "<?php echo 'hello'; ?>".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", owner.bearer()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Send a JPEG or PNG photo."));
    }

    @Test
    void aPhoneGetsNoPublicPhotoButABagCan() throws Exception {
        String phone = add("ELECTRONICS", "Phone");
        mvc.perform(patch(items + "/" + phone).header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\": 0, \"photoPublic\": true}"))
                .andExpect(status().isBadRequest());
        String bag = add("BAG", "Tote bag");
        mvc.perform(patch(items + "/" + bag).header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\": 0, \"photoPublic\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photoPublic").value(true));
    }

    @Test
    void replacingAPhotoDeletesTheOldFile() throws Exception {
        String id = add("BAG", "Gym bag");
        String first = upload(id, png(400, 300));
        assertThat(statusOf(first)).isEqualTo(200);

        String second = upload(id, png(500, 300));
        assertThat(statusOf(second)).isEqualTo(200);
        assertThat(statusOf(first)).isEqualTo(404);

        mvc.perform(delete(items + "/" + id + "/photo").header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photoUrl").doesNotExist());
        assertThat(statusOf(second)).isEqualTo(404);
    }

    // ---- helpers ----

    private String add(String category, String name) throws Exception {
        String body = mvc.perform(post(items).header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\": \"" + category + "\", \"name\": \"" + name
                                + "\", \"dateFound\": \"2026-12-01\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String upload(String id, byte[] photo) throws Exception {
        String body = mvc.perform(multipart(items + "/" + id + "/photo")
                        .file(new MockMultipartFile("photo", "p.png", "image/png", photo))
                        .header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.photoUrl");
    }

    private static byte[] download(String url) throws Exception {
        HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(url)).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(response.statusCode()).isEqualTo(200);
        return response.body();
    }

    private static int statusOf(String url) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.discarding())
                .statusCode();
    }

    private static byte[] png(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.BLUE);
        g.fillOval(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    /**
     * A JPEG with an extra "Exif" block slipped in after the first two bytes, the way a phone camera
     * stores where the photo was taken.
     */
    private static byte[] jpegWithHiddenLocation(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream plain = new ByteArrayOutputStream();
        ImageIO.write(image, "jpeg", plain);
        byte[] jpeg = plain.toByteArray();

        byte[] secret = "Exif\0\0GPS 51.5N 0.12W".getBytes(StandardCharsets.ISO_8859_1);
        int length = secret.length + 2;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg, 0, 2);                                       // FF D8: "this is a JPEG"
        out.write(new byte[] {(byte) 0xFF, (byte) 0xE1, (byte) (length >> 8), (byte) length});  // APP1 block
        out.write(secret);
        out.write(jpeg, 2, jpeg.length - 2);
        return out.toByteArray();
    }
}
