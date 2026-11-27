package com.example.backend.service;

import com.example.backend.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ImageStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void store_validPng_savesFileAndReturnsPublicPath() throws IOException {
        ImageStorageService service = new ImageStorageService(tempDir.toString());

        String path = service.store(png("photo.png"), "task_1");

        assertTrue(path.startsWith("poolpro_uploads/task_1_"));
        assertTrue(path.endsWith(".png"));
        assertTrue(Files.exists(tempDir.resolve(path.substring("poolpro_uploads/".length()))));
    }

    @Test
    void store_usesDetectedFormatInsteadOfFileName() throws IOException {
        ImageStorageService service = new ImageStorageService(tempDir.toString());

        String path = service.store(png("evil.html"), "task_1");

        assertTrue(path.endsWith(".png"));
    }

    @Test
    void store_nonImage_throwsBadRequest() {
        ImageStorageService service = new ImageStorageService(tempDir.toString());
        MockMultipartFile fake = new MockMultipartFile("file", "x.png", "image/png", "not an image".getBytes());

        assertThrows(BadRequestException.class, () -> service.store(fake, "task_1"));
    }

    @Test
    void store_emptyFile_throwsBadRequest() {
        ImageStorageService service = new ImageStorageService(tempDir.toString());
        MockMultipartFile empty = new MockMultipartFile("file", "x.png", "image/png", new byte[0]);

        assertThrows(BadRequestException.class, () -> service.store(empty, "task_1"));
    }

    @Test
    void isUploadedPath_acceptsOnlyUploadedFiles() {
        assertTrue(ImageStorageService.isUploadedPath("poolpro_uploads/task_1_a.png"));
        assertFalse(ImageStorageService.isUploadedPath("https://evil.example/x.png"));
        assertFalse(ImageStorageService.isUploadedPath("poolpro_uploads/../secret.txt"));
        assertFalse(ImageStorageService.isUploadedPath(null));
    }

    private MockMultipartFile png(String fileName) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), "png", out);
        return new MockMultipartFile("file", fileName, "image/png", out.toByteArray());
    }
}