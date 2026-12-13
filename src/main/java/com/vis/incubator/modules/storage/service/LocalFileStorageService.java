package com.vis.incubator.modules.storage.service;

import com.vis.incubator.common.exception.AppException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Local filesystem implementation of FileStorageService.
 * Activated by default or when app.storage.type=local.
 * Files stored here are served statically via WebMvcConfigurer at /uploads/**.
 */
@Service
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);

    private static final long MAX_IMAGE_SIZE_BYTES = 2 * 1024 * 1024L; // 2MB

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "svg"
    );

    private static final Set<String> ALLOWED_IMAGE_MIME_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/svg+xml"
    );

    private static final Set<String> ALLOWED_GENERAL_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "gif", "svg",
            "pdf", "doc", "docx", "ppt", "pptx", "txt"
    );

    private final Path rootStorageLocation;

    public LocalFileStorageService(@Value("${app.storage.upload-dir:./uploads}") String uploadDir) {
        this.rootStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootStorageLocation);
        } catch (IOException e) {
            throw new AppException("Could not initialize file storage directory: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public String storeFile(MultipartFile file, String subDirectory, Long userId) {
        if (file == null || file.isEmpty()) {
            throw new AppException("Cannot store empty or null file", HttpStatus.BAD_REQUEST);
        }

        String rawFileName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
        String extension = getFileExtension(rawFileName);

        if (!ALLOWED_GENERAL_EXTENSIONS.contains(extension)) {
            throw new AppException("File extension ." + extension + " is not permitted. Allowed: " + ALLOWED_GENERAL_EXTENSIONS, HttpStatus.BAD_REQUEST);
        }

        String cleanSubDir = (subDirectory != null && !subDirectory.isBlank())
                ? subDirectory.replaceAll("[^a-zA-Z0-9_-]", "")
                : "general";

        try {
            Path targetDir = this.rootStorageLocation.resolve(cleanSubDir).normalize();
            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
            }

            // Generate unique, collision-proof filename
            String safePrefix = (userId != null) ? "u" + userId + "_" : "";
            String uniqueFileName = safePrefix + UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path destinationFile = targetDir.resolve(uniqueFileName).normalize();

            // Guard against Path Traversal
            if (!destinationFile.getParent().equals(targetDir)) {
                throw new AppException("Cannot store file outside target directory", HttpStatus.BAD_REQUEST);
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
            }

            log.info("File successfully stored at {} for user {}", destinationFile, userId);
            return "/api/files/" + cleanSubDir + "/" + uniqueFileName;

        } catch (IOException ex) {
            log.error("Failed to store file: {}", ex.getMessage(), ex);
            throw new AppException("Failed to store file: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public String storeFile(MultipartFile file, String subDirectory) {
        return storeFile(file, subDirectory, null);
    }

    @Override
    public String storeImageFile(MultipartFile file, String subDirectory) {
        if (file == null || file.isEmpty()) {
            throw new AppException("Cannot upload an empty image file", HttpStatus.BAD_REQUEST);
        }

        // 1. Strict Size Check (Max 2MB)
        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new AppException("File size (" + (file.getSize() / 1024) + " KB) exceeds maximum allowed limit of 2MB (2048 KB)", HttpStatus.BAD_REQUEST);
        }

        // 2. Strict Extension Validation
        String rawFileName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "image");
        String extension = getFileExtension(rawFileName);

        if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
            throw new AppException("Image format '." + extension + "' is not supported. Allowed formats: JPG, PNG, WebP, SVG", HttpStatus.BAD_REQUEST);
        }

        // 3. Strict Content-Type Validation if provided
        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()) {
            String normalizedMime = contentType.toLowerCase(Locale.ROOT).trim();
            // Allow matching mime or generic octet-stream fallback if extension is strictly verified
            if (!ALLOWED_IMAGE_MIME_TYPES.contains(normalizedMime) && !normalizedMime.equals("application/octet-stream")) {
                throw new AppException("Content-Type '" + contentType + "' is not supported for images. Allowed: JPG, PNG, WebP, SVG", HttpStatus.BAD_REQUEST);
            }
        }

        String cleanSubDir = (subDirectory != null && !subDirectory.isBlank() && !subDirectory.equalsIgnoreCase("root"))
                ? subDirectory.replaceAll("[^a-zA-Z0-9_-]", "")
                : "";

        try {
            Path targetDir = cleanSubDir.isEmpty()
                    ? this.rootStorageLocation
                    : this.rootStorageLocation.resolve(cleanSubDir).normalize();

            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
            }

            // Generate clean unique filename
            String uniqueFileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path destinationFile = targetDir.resolve(uniqueFileName).normalize();

            // Guard against Path Traversal
            if (!destinationFile.getParent().equals(targetDir)) {
                throw new AppException("Cannot store file outside target directory", HttpStatus.BAD_REQUEST);
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
            }

            log.info("Image successfully stored at {}", destinationFile);

            // Returns public URL served directly by WebMvcConfigurer at /uploads/**
            if (cleanSubDir.isEmpty()) {
                return "/uploads/" + uniqueFileName;
            } else {
                return "/uploads/" + cleanSubDir + "/" + uniqueFileName;
            }

        } catch (IOException ex) {
            log.error("Failed to store image: {}", ex.getMessage(), ex);
            throw new AppException("Failed to store image: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public Resource loadFileAsResource(String subDirectory, String fileName) {
        String cleanSubDir = (subDirectory != null && !subDirectory.isBlank())
                ? subDirectory.replaceAll("[^a-zA-Z0-9_-]", "")
                : "general";

        try {
            Path filePath = this.rootStorageLocation.resolve(cleanSubDir).resolve(fileName).normalize();

            // Path traversal defense
            if (!filePath.startsWith(this.rootStorageLocation)) {
                throw new AppException("Access denied to file outside storage bounds", HttpStatus.FORBIDDEN);
            }

            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new ResourceNotFoundException("File not found or not readable: " + fileName);
            }
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid file URL path: " + fileName);
        }
    }

    @Override
    public void deleteFile(String subDirectory, String fileName) {
        String cleanSubDir = (subDirectory != null && !subDirectory.isBlank())
                ? subDirectory.replaceAll("[^a-zA-Z0-9_-]", "")
                : "general";

        try {
            Path filePath = this.rootStorageLocation.resolve(cleanSubDir).resolve(fileName).normalize();
            if (filePath.startsWith(this.rootStorageLocation)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException e) {
            log.warn("Could not delete file {}/{}: {}", cleanSubDir, fileName, e.getMessage());
        }
    }

    private String getFileExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < filename.length() - 1) {
            return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        }
        return "";
    }
}
