package com.foundhive.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import javax.imageio.ImageIO;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.model.Role;
import com.foundhive.support.RecordingEmailSender;
import com.foundhive.support.TestAccounts.Account;
import com.foundhive.support.TestAccounts;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Lesson 10: the QR code, and what the public can (and can't) see without logging in.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PublicBoxApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RecordingEmailSender emails;

    private Account owner;
    private String code;
    private String box;

    @BeforeEach
    void createInstitution() throws Exception {
        owner = new TestAccounts(mvc, emails).newOwner("qr");
        String body = mvc.perform(get(owner.base()).header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        code = JsonPath.read(body, "$.publicCode");
        assertThat((String) JsonPath.read(body, "$.boxLink")).endsWith("/b/" + code);
        box = "/api/v1/public/boxes/" + code;
    }

    @Test
    void thePublicSeeOnlyItemsInTheBoxAndOnlyTheirPublicPart() throws Exception {
        add("""
                {"category": "OTHER", "name": "Blue umbrella", "dateFound": "2026-12-01",
                 "privateDetails": "Initials R.K. on the handle", "building": "Library", "room": "Quiet room"}
                """);
        add("""
                {"category": "ELECTRONICS", "name": "Phone", "dateFound": "2026-12-02",
                 "brand": "Samsung", "serialNumber": "R58N12345"}
                """);
        String returned = add("""
                {"category": "OTHER", "name": "Old scarf", "dateFound": "2026-11-20"}
                """);
        mvc.perform(put(owner.base() + "/items/" + returned + "/status").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"RETURNED\", \"version\": 0}"))
                .andExpect(status().isOk());

        // No Authorization header at all: a stranger who scanned the poster.
        mvc.perform(get(box))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.institutionName").value("qr"))
                .andExpect(jsonPath("$.itemsInTheBox").value(2));
        String body = mvc.perform(get(box + "/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Phone"))
                .andExpect(jsonPath("$.content[1].name").value("Blue umbrella"))
                .andExpect(jsonPath("$.content[1].building").value("Library"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("Initials", "Quiet room", "Samsung", "R58N12345", "privateDetails");
    }

    @Test
    void searchingByWordsAndCategory() throws Exception {
        add("{\"category\": \"OTHER\", \"name\": \"Blue umbrella\", \"dateFound\": \"2026-12-01\"}");
        add("{\"category\": \"BAG\", \"name\": \"Black rucksack\", \"description\": \"Has a blue keyring\", "
                + "\"dateFound\": \"2026-12-01\"}");

        mvc.perform(get(box + "/items").param("q", "BLUE"))
                .andExpect(jsonPath("$.content", hasSize(2)));
        mvc.perform(get(box + "/items").param("q", "umbr"))
                .andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get(box + "/items").param("q", "blue").param("category", "BAG"))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Black rucksack"));
        // "%" means "anything" in LIKE. Escaped, it only matches a real % sign, and no item has one.
        mvc.perform(get(box + "/items").param("q", "%"))
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void hiddenItemsAreCountedButNeverListed() throws Exception {
        add("{\"category\": \"OTHER\", \"name\": \"Blue umbrella\", \"dateFound\": \"2026-12-01\"}");
        String wallet = add("{\"category\": \"ACCESSORY\", \"name\": \"Brown wallet\", \"dateFound\": \"2026-12-01\", "
                + "\"hidden\": true}");
        String passport = add("{\"category\": \"DOCUMENT\", \"name\": \"Passport\", \"dateFound\": \"2026-12-01\", "
                + "\"documentType\": \"Passport\", \"ownerName\": \"A. Person\"}");

        mvc.perform(get(box))
                .andExpect(jsonPath("$.itemsInTheBox").value(1))
                .andExpect(jsonPath("$.privateItems").value(2));
        String list = mvc.perform(get(box + "/items"))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        assertThat(list).doesNotContain("wallet", "Passport");
        mvc.perform(get(box + "/items/" + wallet)).andExpect(status().isNotFound());

        // Documents can't be listed; anything else can be listed again.
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(owner.base() + "/items/" + passport)
                        .header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\": 0, \"hidden\": false}"))
                .andExpect(status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(owner.base() + "/items/" + wallet)
                        .header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\": 0, \"hidden\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hidden").value(false));
        mvc.perform(get(box)).andExpect(jsonPath("$.itemsInTheBox").value(2));
    }

    @Test
    void searchingByDateAndPlace() throws Exception {
        add("{\"category\": \"OTHER\", \"name\": \"Umbrella\", \"dateFound\": \"2026-11-01\", \"building\": \"Terrace\"}");
        add("{\"category\": \"OTHER\", \"name\": \"Scarf\", \"dateFound\": \"2026-12-10\", \"building\": \"Main room\", "
                + "\"room\": \"Window seats\"}");
        add("{\"category\": \"OTHER\", \"name\": \"Gloves\", \"dateFound\": \"2026-12-11\"}");

        mvc.perform(get(box)).andExpect(jsonPath("$.places", hasSize(2)));
        mvc.perform(get(box + "/items").param("from", "2026-12-01"))
                .andExpect(jsonPath("$.content", hasSize(2)));
        mvc.perform(get(box + "/items").param("place", "terrace"))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Umbrella"));
        mvc.perform(get(box + "/items").param("place", "window"))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Scarf"));
        mvc.perform(get(box + "/items").param("place", "terrace").param("from", "2026-12-01"))
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void anUnknownCodeIs404AndThePublicCantChangeAnything() throws Exception {
        mvc.perform(get("/api/v1/public/boxes/notARealCode/items"))
                .andExpect(status().isNotFound());
        mvc.perform(post(box + "/items").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void theQrCodeHoldsTheBoxLink() throws Exception {
        byte[] png = mvc.perform(get(owner.base() + "/qr.png").header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(readQr(png)).endsWith("/b/" + code);

        // A phone camera opens the link: a small page that opens the app at this box.
        String linkPage = mvc.perform(get("/b/" + code))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(linkPage).contains("foundhive://box/" + code);
        mvc.perform(get("/b/<script>")).andExpect(status().isNotFound());

        byte[] poster = mvc.perform(get(owner.base() + "/poster.png").header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        BufferedImage page = ImageIO.read(new ByteArrayInputStream(poster));
        assertThat(page.getWidth()).isEqualTo(1240);
        assertThat(readQr(poster)).endsWith("/b/" + code);
    }

    @Test
    void onlyAnOwnerCanMakeANewCodeAndTheOldOneStopsWorking() throws Exception {
        Account staff = new TestAccounts(mvc, emails).newMember(owner, Role.STAFF);
        mvc.perform(post(owner.base() + "/public-code").header("Authorization", staff.bearer()))
                .andExpect(status().isForbidden());

        String body = mvc.perform(post(owner.base() + "/public-code").header("Authorization", owner.bearer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String newCode = JsonPath.read(body, "$.publicCode");
        assertThat(newCode).isNotEqualTo(code).hasSize(10);

        mvc.perform(get(box)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/public/boxes/" + newCode)).andExpect(status().isOk());
    }

    // ---- helpers ----

    private String add(String json) throws Exception {
        String body = mvc.perform(post(owner.base() + "/items").header("Authorization", owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    /** Reads a QR code back out of a picture, like a phone camera would. */
    private static String readQr(byte[] png) throws Exception {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
        var source = new RGBLuminanceSource(image.getWidth(), image.getHeight(), pixels);
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText();
    }
}
