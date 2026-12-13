package com.vis.incubator.modules.courses.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.common.security.CustomUserDetails;
import com.vis.incubator.modules.courses.dto.CourseDtos.*;
import com.vis.incubator.modules.courses.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/courses", "/api/v1/courses"})
@RequiredArgsConstructor
public class CourseController {
    private final CourseService service;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<CourseView>>> list(
            @AuthenticationPrincipal CustomUserDetails actor,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("Courses retrieved", service.list(actor, category, page, size)));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<CourseDetail>> detail(@PathVariable String slug,
            @AuthenticationPrincipal CustomUserDetails actor) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("Course retrieved", service.detail(slug, actor)));
    }

    @PostMapping("/{id}/enroll")
    @PreAuthorize("hasAnyRole('VENTURE', 'LEARNER')")
    public ApiResponse<EnrollmentView> enroll(@PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails actor) {
        return ApiResponse.success("Enrollment retrieved or created", service.enroll(id, actor));
    }

    @PatchMapping("/lessons/{lessonId}/progress")
    @PreAuthorize("hasAnyRole('VENTURE', 'LEARNER')")
    public ApiResponse<ProgressView> progress(@PathVariable Long lessonId,
            @Valid @RequestBody UpdateProgress request, @AuthenticationPrincipal CustomUserDetails actor) {
        return ApiResponse.success("Progress updated", service.updateProgress(lessonId, request.completionPercentage(), actor));
    }

    @PostMapping("/{courseId}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'MENTOR')")
    public ApiResponse<PermissionView> assign(@PathVariable Long courseId,
            @Valid @RequestBody AssignCourse request, @AuthenticationPrincipal CustomUserDetails actor) {
        return ApiResponse.success("Course access granted", service.assign(courseId, request.targetUserId(), actor));
    }
}
