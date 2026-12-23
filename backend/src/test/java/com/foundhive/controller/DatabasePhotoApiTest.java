package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.Duration;

import javax.imageio.ImageIO;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.storage.DatabasePhotoStorage;
import com.foundhive.storage.S3PhotoStorage;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts;
import com.foundhive.support.TestAccounts.Account;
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
 * Photos kept in the database: the API hands them out through signed links that run out, and photos
 * saved in S3 storage before the switch are copied in the first time someone asks for them.
 */
@SpringBootTest(properties = "foundhive.storage.kind=database")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DatabasePhotoApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private DatabasePhotoStorage storage;

    @Autowired
    private S3PhotoStorage s3;

    private Account owner;
    private String items;

    @BeforeEach
    void createInstitution() throws Exception {
        owner = new TestAccounts(mvc, emails).newOwner("dbphoto");
        items = owner.base() + "/items";
    }

    @Test
    void anUploadedPhotoComesBackFromTheApi() throws Exception {
        String link = upload(add("BAG", "Tote bag"), png(400, 300));
        assertThat(link).contains(DatabasePhotoStorage.PATH + "?key=");

        byte[] jpeg = mvc.perform(get(link))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(ImageIO.read(new ByteArrayInputStream(jpeg)).getWidth()).isEqualTo(400);
    }

    @Test
    void aChangedOrExpiredLinkIsRefused() throws Exception {
        String link = upload(add("BAG", "Gym bag"), png(300, 300));
        mvc.perform(get(link.replaceAll("sig=[0-9a-f]{4}", "sig=0000"))).andExpect(status().isForbidden());

        String key = link.substring(link.indexOf("key=") + 4, link.indexOf("&expires="));
        String expired = storage.temporaryLink(key, Duration.ofSeconds(-5));
        mvc.perform(get(expired)).andExpect(status().isForbidden());
    }

    @Test
    void aReplacedPhotoIsGone() throws Exception {
        String id = add("BAG", "Rucksack");
        String first = upload(id, png(400, 300));
        upload(id, png(500, 300));
        mvc.perform(get(first)).andExpect(status().isNotFound());
    }

    @Test
    void aPhotoStillInS3IsCopiedInWhenFirstAskedFor() throws Exception {
        String key = "institutions/older/items/older/photo.jpg";
        byte[] jpeg = png(200, 100);
        s3.save(key, jpeg);

        mvc.perform(get(storage.temporaryLink(key, Duration.ofMinutes(5)))).andExpect(status().isOk());
        s3.delete(key);
        assertThat(storage.load(key)).isEqualTo(jpeg);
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
}
