package com.dineflow.controller;

import com.dineflow.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

/** Admin-only image upload for dishes. Returns a URL like /uploads/<random>.jpg to save on the dish. */
@RestController
@RequestMapping("/api/admin/images")
public class ImageController {
    private final Path dir;

    public ImageController(@Value("${app.upload-dir:uploads}") String uploadDir) throws IOException {
        this.dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.dir);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw ApiException.bad("Please choose an image");
        byte[] bytes = file.getBytes();
        String ext = detectType(bytes);
        if (ext == null) throw ApiException.bad("Only JPG, PNG, GIF or WebP images are allowed");
        // The name is random and the extension comes from the file's real content, never from the user's file name.
        String name = UUID.randomUUID() + "." + ext;
        Files.write(dir.resolve(name), bytes);
        return Map.of("url", "/uploads/" + name);
    }

    /** Checks the first bytes of the file (its "magic number") instead of trusting the file name. */
    private static String detectType(byte[] b) {
        if (b.length < 12) return null;
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "jpg";
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "png";
        if (new String(b, 0, 4, StandardCharsets.US_ASCII).equals("GIF8")) return "gif";
        if (new String(b, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                && new String(b, 8, 4, StandardCharsets.US_ASCII).equals("WEBP")) return "webp";
        return null;
    }
}
