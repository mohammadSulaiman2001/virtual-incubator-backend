package com.vis.incubator.modules.courses.service;

import com.vis.incubator.common.exception.AppException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class CourseVideoServiceTest {
    @Test
    void validatesPrivateObjectUrisAndFailsClosedWithoutConfiguredStorage() {
        CourseVideoService service = new CourseVideoService("", "us-east-1", "courses/", 300);
        service.validate("s3://private-bucket/courses/module/intro.mp4");
        for (String invalid : List.of("https://public.example/video.mp4", "/uploads/video.mp4",
                "s3://bucket", "s3://bucket/courses/", "s3://bucket/other/video.mp4",
                "s3://bucket/courses/../secret", "s3://bucket/courses/%2e%2e/secret",
                "s3://user@bucket/courses/video.mp4", "s3://bucket/courses/video.mp4?token=old")) {
            assertThatThrownBy(() -> service.validate(invalid)).isInstanceOf(AppException.class);
        }
        assertThatThrownBy(() -> service.playbackUrl("s3://private-bucket/courses/intro.mp4"))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        service.close();
    }

    @Test
    void preventsSigningObjectsFromAnUnconfiguredBucket() {
        CourseVideoService service = new CourseVideoService("allowed-bucket", "us-east-1", "courses/", 300);
        try {
            assertThatThrownBy(() -> service.validate("s3://another-bucket/courses/intro.mp4")).isInstanceOf(AppException.class);
        } finally { service.close(); }
    }
}
