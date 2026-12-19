package com.accident.system.report;

import com.accident.system.entity.Accident;
import com.accident.system.entity.User;
import com.accident.system.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:photo_test")
@AutoConfigureMockMvc
class AccidentPhotoTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired AccidentRepository accidents;
    @Autowired AccidentPhotoRepository photos;

    private Long id;
    private String url;
    private User owner;
    private MockMultipartFile png;

    @BeforeEach
    void setup() throws Exception {
        owner = users.findByEmail("citizen@demo.com").orElseThrow();
        Accident report = new Accident();
        report.setReporterId(owner.getId());
        id = accidents.save(report).getId();
        url = "/api/accidents/" + id + "/photo";
        png = image("png");
    }

    private MockMultipartFile image(String format) throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB), format, out);
        return new MockMultipartFile("photo", "test." + format, "image/" + format, out.toByteArray());
    }

    private RequestPostProcessor signedIn(User user) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(user, null, List.of()));
    }

    @Test
    void ownerCanSaveViewAndReplacePhotoPrivately() throws Exception {
        mvc.perform(get(url).with(signedIn(owner))).andExpect(status().isNotFound());
        for (var file : List.of(png, image("jpeg"))) {
            mvc.perform(multipart(url).file(file).with(signedIn(owner)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.photoUrl").value(url));
            assertThat(accidents.findById(id).orElseThrow().getPhotoUrl()).isEqualTo(url);
            mvc.perform(get(url).with(signedIn(owner)))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(content().contentType(file.getContentType()))
                    .andExpect(content().bytes(file.getBytes()));
        }
        mvc.perform(get("/api/accidents/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.intValue()))
                .andExpect(jsonPath("$[0].photoUrl").doesNotExist());
    }

    @ParameterizedTest
    @ValueSource(strings = {"admin@demo.com", "volunteer@demo.com"})
    void othersCannotViewOrReplace(String email) throws Exception {
        User other = users.findByEmail(email).orElseThrow();
        mvc.perform(multipart(url).file(png).with(signedIn(owner))).andExpect(status().isOk());
        mvc.perform(get(url).with(signedIn(other))).andExpect(status().isForbidden());
        mvc.perform(multipart(url).file(image("jpeg")).with(signedIn(other)))
                .andExpect(status().isForbidden());
        assertThat(photos.findById(id).orElseThrow().getData()).isEqualTo(png.getBytes());
    }

    @Test
    void anonymousAccessDenied() throws Exception {
        mvc.perform(multipart(url).file(png)).andExpect(status().isUnauthorized());
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }

    @Test
    void unknownAccident() throws Exception {
        mvc.perform(multipart("/api/accidents/-1/photo").file(png).with(signedIn(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingEmptyAndFakeImagesRejected() throws Exception {
        mvc.perform(multipart(url).with(signedIn(owner))).andExpect(status().isBadRequest());
        for (byte[] bytes : List.of(new byte[0], "fake".getBytes(), java.util.Arrays.copyOf(png.getBytes(), 12))) {
            var file = new MockMultipartFile("photo", "fake.png", "image/png", bytes);
            mvc.perform(multipart(url).file(file).with(signedIn(owner))).andExpect(status().isBadRequest());
        }
        assertThat(photos.existsById(id)).isFalse();
    }

    @Test
    void unsupportedOrMismatchedTypeCannotReplacePhoto() throws Exception {
        mvc.perform(multipart(url).file(png).with(signedIn(owner))).andExpect(status().isOk());
        for (String type : List.of("image/gif", "image/jpeg")) {
            var file = new MockMultipartFile("photo", "test", type, png.getBytes());
            mvc.perform(multipart(url).file(file).with(signedIn(owner)))
                    .andExpect(status().isUnsupportedMediaType());
        }
        assertThat(photos.findById(id).orElseThrow().getData()).isEqualTo(png.getBytes());
    }

    @Test
    void compressedImageWithTooManyPixels() throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(5000, 4001, BufferedImage.TYPE_BYTE_BINARY), "png", out);
        var file = new MockMultipartFile("photo", "large.png", "image/png", out.toByteArray());
        mvc.perform(multipart(url).file(file).with(signedIn(owner)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Use a photo up to 20 megapixels"));
        assertThat(photos.existsById(id)).isFalse();
    }

    @Test
    void tooLarge() throws Exception {
        var file = new MockMultipartFile("photo", "big.png", "image/png", new byte[5 * 1024 * 1024 + 1]);
        mvc.perform(multipart(url).file(file).with(signedIn(owner))).andExpect(status().is(413));
        assertThat(photos.existsById(id)).isFalse();
    }
}
