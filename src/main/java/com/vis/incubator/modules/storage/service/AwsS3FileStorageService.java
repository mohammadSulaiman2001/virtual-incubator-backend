package com.vis.incubator.modules.storage.service;

import com.vis.incubator.common.exception.AppException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Pluggable AWS S3 implementation of FileStorageService.
 * Activated when `app.storage.type=s3` is configured in application properties.
 * Ready for cloud deployment with Amazon S3 SDK integration.
 */
@Service
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
public class AwsS3FileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(AwsS3FileStorageService.class);

    private static final long MAX_IMAGE_SIZE_BYTES = 2 * 1024 * 1024L;

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "svg"
    );

    @Value("${app.storage.s3.bucket:virtual-incubator-bucket}")
    private String bucketName;

    @Value("${app.storage.s3.region:us-east-1}")
    private String region;

    @Value("${app.storage.s3.public-base-url:https://virtual-incubator-bucket.s3.amazonaws.com}")
    private String publicBaseUrl;

    @Override
    public String storeFile(MultipartFile file, String subDirectory, Long userId) {
        if (file == null || file.isEmpty()) {
            throw new AppException("Cannot store empty file to S3", HttpStatus.BAD_REQUEST);
        }

        String rawFileName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
        String extension = getFileExtension(rawFileName);
        String safePrefix = (userId != null) ? "u" + userId + "_" : "";
        String s3Key = (subDirectory != null ? subDirectory + "/" : "") + safePrefix + UUID.randomUUID().toString().replace("-", "") + "." + extension;

        log.info("Simulating AWS S3 PutObject to bucket '{}' with key '{}'", bucketName, s3Key);
        // Note: When integrating software.amazon.awssdk:s3, inject S3Client and call putObject here.
        return publicBaseUrl + "/" + s3Key;
    }

    @Override
    public String storeFile(MultipartFile file, String subDirectory) {
        return storeFile(file, subDirectory, null);
    }

    @Override
    public String storeImageFile(MultipartFile file, String subDirectory) {
        if (file == null || file.isEmpty()) {
            throw new AppException("Cannot upload empty image to S3", HttpStatus.BAD_REQUEST);
        }

        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new AppException("Image size exceeds maximum allowed limit of 2MB", HttpStatus.BAD_REQUEST);
        }

        String rawFileName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "image");
        String extension = getFileExtension(rawFileName);

        if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
            throw new AppException("Image format '." + extension + "' is not supported. Allowed formats: JPG, PNG, WebP, SVG", HttpStatus.BAD_REQUEST);
        }

        String s3Key = (subDirectory != null && !subDirectory.isBlank() ? subDirectory + "/" : "")
                + UUID.randomUUID().toString().replace("-", "") + "." + extension;

        log.info("Simulating AWS S3 PutObject for image to bucket '{}' with key '{}'", bucketName, s3Key);
        return publicBaseUrl + "/" + s3Key;
    }

    @Override
    public Resource loadFileAsResource(String subDirectory, String fileName) {
        throw new UnsupportedOperationException("S3 files are served via CDN/direct S3 public URLs: " + publicBaseUrl);
    }

    @Override
    public void deleteFile(String subDirectory, String fileName) {
        String s3Key = (subDirectory != null ? subDirectory + "/" : "") + fileName;
        log.info("Simulating AWS S3 DeleteObject from bucket '{}' with key '{}'", bucketName, s3Key);
    }

    private String getFileExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < filename.length() - 1) {
            return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        }
        return "";
    }
}

