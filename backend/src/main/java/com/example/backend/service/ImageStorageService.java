package com.example.backend.service;

import com.example.backend.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.Locale;

@Service
public class ImageStorageService {

    public static final String PUBLIC_PREFIX = "poolpro_uploads/";
    private static final long MAX_PIXELS = 40_000_000L;

    private final Path uploadDir;

    public ImageStorageService(@Value("${poolpro.upload-dir:poolpro_uploads}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /** Putanja koja pokazuje na već uploadovani fajl (bez vanjskih URL-ova i bez "..") */
    public static boolean isUploadedPath(String imagePath) {
        return imagePath != null && imagePath.startsWith(PUBLIC_PREFIX) && !imagePath.contains("..");
    }

    /** Provjerava i čuva sliku, vraća relativnu putanju (poolpro_uploads/ime). */
    public String store(MultipartFile file, String namePrefix) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file is required");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read uploaded file", e);
        }

        ImageInfo info = inspect(bytes);
        String fileName = namePrefix
                + "_" + info.width() + "x" + info.height()
                + "_" + bytes.length
                + "_" + sha256(bytes).substring(0, 12)
                + info.extension();

        Path target = uploadDir.resolve(fileName).normalize();
        if (!target.startsWith(uploadDir)) {
            throw new BadRequestException("Invalid image file name");
        }

        try {
            Files.createDirectories(uploadDir);
            Files.write(target, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to store file on disk", e);
        }

        return PUBLIC_PREFIX + fileName;
    }

    private ImageInfo inspect(byte[] bytes) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers == null || !readers.hasNext()) {
                throw new BadRequestException("Invalid image file");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if ((long) width * height > MAX_PIXELS) {
                    throw new BadRequestException("Image is too large");
                }

                String extension = switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "jpeg", "jpg" -> ".jpg";
                    case "png" -> ".png";
                    case "gif" -> ".gif";
                    case "bmp" -> ".bmp";
                    default -> throw new BadRequestException("Unsupported image format");
                };
                return new ImageInfo(width, height, extension);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new BadRequestException("Invalid image file");
        }
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private record ImageInfo(int width, int height, String extension) {}
}