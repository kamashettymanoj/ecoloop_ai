package com.ecoloop.service;

import com.ecoloop.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Local-disk storage adapter (dev/demo default).
 * Security: MIME whitelist, size enforced by Spring (5 MB), random file names,
 * stored under uploads/. Replace with object storage in production.
 */
@Component
public class LocalStorageAdapter implements StorageAdapter {

    private static final Set<String> ALLOWED_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final Path root;

    public LocalStorageAdapter(@Value("${ecoloop.storage.upload-dir}") String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create upload directory " + root, e);
        }
    }

    @Override
    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file is empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException("Unsupported image type. Allowed: JPEG, PNG, WEBP, GIF");
        }
        String ext = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".gif";
        };
        String fileName = UUID.randomUUID() + ext;
        Path target = root.resolve(fileName);
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BadRequestException("Failed to store image: " + e.getMessage());
        }
        return "/uploads/" + fileName;
    }

    @Override
    public List<String> storeImages(List<MultipartFile> files) {
        return files.stream().map(this::storeImage).toList();
    }

    @Override
    public void delete(String urlPath) {
        if (urlPath == null || !urlPath.startsWith("/uploads/")) {
            return;
        }
        try {
            Files.deleteIfExists(root.resolve(urlPath.substring("/uploads/".length())));
        } catch (IOException ignored) {
            // best-effort cleanup; orphaned files are harmless
        }
    }
}
