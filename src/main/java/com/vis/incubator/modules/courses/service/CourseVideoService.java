package com.vis.incubator.modules.courses.service;

import com.vis.incubator.common.exception.AppException;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import java.net.URI;
import java.time.Duration;

/** Course videos never use the application's public /uploads or /api/files routes. */
@Service
public class CourseVideoService {
    private final String bucket;
    private final String prefix;
    private final Duration lifetime;
    private final S3Presigner presigner;

    public CourseVideoService(@Value("${app.courses.video.bucket:}") String bucket,
                              @Value("${app.courses.video.region:us-east-1}") String region,
                              @Value("${app.courses.video.prefix:courses/}") String prefix,
                              @Value("${app.courses.video.ttl-seconds:300}") long ttlSeconds) {
        if (ttlSeconds < 1 || ttlSeconds > 900 || prefix.isBlank() || !prefix.endsWith("/")) {
            throw new IllegalArgumentException("Course video TTL must be 1..900 seconds and prefix must end in /");
        }
        this.bucket = bucket;
        this.prefix = prefix;
        this.lifetime = Duration.ofSeconds(ttlSeconds);
        this.presigner = bucket.isBlank() ? null : S3Presigner.builder().region(Region.of(region)).build();
    }

    public void validate(String location) {
        try {
            URI uri = URI.create(location);
            String key = uri.getPath() == null ? "" : uri.getPath().substring(1);
            if (!"s3".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getPort() != -1 || uri.getQuery() != null || uri.getFragment() != null
                    || !key.startsWith(prefix) || key.length() <= prefix.length()
                    || key.contains("..") || key.contains("\\")
                    || (!bucket.isBlank() && !bucket.equals(uri.getHost()))) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException | IndexOutOfBoundsException ex) {
            throw new AppException("video_url must be a private s3://bucket/" + prefix + "object URI in the configured bucket");
        }
    }

    public String playbackUrl(String location) {
        validate(location);
        if (presigner == null) {
            throw new AppException("Course video storage is not configured", HttpStatus.SERVICE_UNAVAILABLE);
        }
        URI uri = URI.create(location);
        try {
            return presigner.presignGetObject(request -> request.signatureDuration(lifetime)
                    .getObjectRequest(object -> object.bucket(bucket).key(uri.getPath().substring(1))))
                    .url().toExternalForm();
        } catch (RuntimeException ex) {
            throw new AppException("Course video storage is unavailable", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    @PreDestroy
    void close() { if (presigner != null) presigner.close(); }
}
