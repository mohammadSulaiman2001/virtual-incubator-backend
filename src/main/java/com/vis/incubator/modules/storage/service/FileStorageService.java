package com.vis.incubator.modules.storage.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Pluggable file storage interface supporting local filesystem and cloud providers (e.g., AWS S3).
 */
public interface FileStorageService {

    /**
     * Stores an uploaded file securely under the specified subdirectory with user-based prefixes.
     * Sanitizes filename, validates file size and extension, and avoids path traversal attacks.
     *
     * @param file         the uploaded MultipartFile
     * @param subDirectory target folder (e.g., "photos", "documents")
     * @param userId       the ID of the uploading user
     * @return accessible relative URL path (e.g., "/api/files/photos/1_abc123.jpg")
     */
    String storeFile(MultipartFile file, String subDirectory, Long userId);

    /**
     * Stores an uploaded file under the specified subdirectory without a user prefix.
     *
     * @param file         the uploaded MultipartFile
     * @param subDirectory target folder (e.g., "uploads", "cms")
     * @return accessible relative URL path
     */
    String storeFile(MultipartFile file, String subDirectory);

    /**
     * Stores an uploaded CMS or public image file after applying strict validations:
     * - Max size: 2MB (2,097,152 bytes)
     * - Allowed formats: JPG, PNG, WebP, SVG
     *
     * @param file         the MultipartFile to validate and store
     * @param subDirectory optional subfolder (e.g. "cms", or null/empty for root uploads)
     * @return public relative URL starting with "/uploads/..."
     */
    String storeImageFile(MultipartFile file, String subDirectory);

    /**
     * Loads a stored file as a Spring Resource for streaming or downloading.
     *
     * @param subDirectory folder name
     * @param fileName     safe file name
     * @return Resource streamable to client
     */
    Resource loadFileAsResource(String subDirectory, String fileName);

    /**
     * Deletes a stored file if it exists.
     *
     * @param subDirectory folder name
     * @param fileName     file name to delete
     */
    void deleteFile(String subDirectory, String fileName);
}
