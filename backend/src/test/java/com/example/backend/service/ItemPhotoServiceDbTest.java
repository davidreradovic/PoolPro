package com.example.backend.service;
import com.example.backend.dto.*;
import com.example.backend.entity.*;
import com.example.backend.exception.*;
import com.example.backend.mapper.*;
import com.example.backend.repository.*;
import com.example.backend.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ItemPhotoService.class, ImageStorageService.class, ItemPhotoMapperImpl.class,
        ImageUrlResolver.class, TestData.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:itemphototest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "poolpro.upload-dir=target/test-uploads"
})
class ItemPhotoServiceDbTest {

    @Autowired ItemPhotoService itemPhotoService;
    @Autowired TestData data;

    @BeforeEach
    void setUp() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void addByPath_unknownItem_throwsNotFound() {
        ItemPhotoRequest request = new ItemPhotoRequest();
        request.setItemId(99999);
        request.setImg("poolpro_uploads/x.png");
        request.setTitle("Photo");

        assertThrows(ResourceNotFoundException.class, () -> itemPhotoService.addByPath(request));
    }

    @Test
    void upload_storesFileAndLinksPhotoToItem() throws IOException {
        Integer item = data.newItem(5, "10.00");

        ItemPhotoResponse photo = itemPhotoService.upload(item, png(), null, false);

        assertEquals(item, photo.getItemId());
        assertEquals("Pumpa", photo.getTitle());
        assertEquals(1, itemPhotoService.getPhotos(item).size());
    }

    @Test
    void upload_withReplaceExisting_leavesOnlyNewPhoto() throws IOException {
        Integer item = data.newItem(5, "10.00");
        itemPhotoService.upload(item, png(), "First", false);

        itemPhotoService.upload(item, png(), "Second", true);

        List<ItemPhotoResponse> photos = itemPhotoService.getPhotos(item);
        assertEquals(1, photos.size());
        assertEquals("Second", photos.get(0).getTitle());
    }

    private MockMultipartFile png() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), "png", out);
        return new MockMultipartFile("file", "photo.png", "image/png", out.toByteArray());
    }
}
