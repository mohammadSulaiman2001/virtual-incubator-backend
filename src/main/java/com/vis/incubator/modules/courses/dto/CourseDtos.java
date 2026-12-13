package com.vis.incubator.modules.courses.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.vis.incubator.modules.courses.model.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class CourseDtos {
    private CourseDtos() { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record WriteCourse(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 180) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") String slug,
        @Size(max = 100000) String description,
        @Size(max = 150) String instructorName,
        @Size(max = 2048) String thumbnailUrl,
        @Size(max = 100) String category,
        boolean published,
        boolean isPaid,
        @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
        @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotNull VisibilityLevel visibilityLevel,
        @Size(max = 200) List<@NotNull @Valid WriteLesson> lessons
    ) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record WriteLesson(
        @NotBlank @Size(max = 150) String title,
        @Min(0) int sequenceOrder,
        @NotBlank @Size(max = 2048) String videoUrl,
        @Min(0) @Max(100000) int durationMinutes
    ) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record AssignCourse(@NotNull @Positive @JsonAlias("targetUserId") Long targetUserId) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UpdateProgress(@NotNull @Min(0) @Max(100) @JsonAlias("completionPercentage") Integer completionPercentage) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CourseView(Long id, String title, String slug, String description,
        String instructorName, String thumbnailUrl, String category, boolean published,
        boolean isPaid, BigDecimal price, String currency, VisibilityLevel visibilityLevel,
        Long createdByUserId, String createdByRealm, Instant createdAt, Instant updatedAt) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record LessonView(Long id, String title, int sequenceOrder, String videoUrl,
        int durationMinutes, Instant createdAt) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CourseDetail(CourseView course, List<LessonView> lessons, boolean contentUnlocked,
        EnrollmentView enrollment) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EnrollmentView(Long id, Long userId, Long courseId, int progressPercentage,
        boolean completed, PaymentStatus paymentStatus, Instant enrolledAt, Instant lastAccessedAt) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PermissionView(Long id, Long courseId, Long targetUserId, Long assignedByUserId,
        String assignedByRealm, Instant assignedAt) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ProgressView(Long lessonId, int completionPercentage, EnrollmentView enrollment) { }
}
