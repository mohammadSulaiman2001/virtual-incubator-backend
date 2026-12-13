package com.vis.incubator.modules.courses.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.common.security.CustomUserDetails;
import com.vis.incubator.modules.courses.dto.CourseDtos.*;
import com.vis.incubator.modules.courses.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/admin-or-mentor/courses", "/api/v1/admin-or-mentor/courses"})
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'MENTOR')")
@RequiredArgsConstructor
public class CourseManagementController {
    private final CourseService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CourseView> create(@Valid @RequestBody WriteCourse request,
            @AuthenticationPrincipal CustomUserDetails actor) {
        return ApiResponse.success("Course created", service.create(request, actor));
    }

    @PutMapping("/{courseId}")
    public ApiResponse<CourseView> update(@PathVariable Long courseId, @Valid @RequestBody WriteCourse request,
            @AuthenticationPrincipal CustomUserDetails actor) {
        return ApiResponse.success("Course updated", service.update(courseId, request, actor));
    }

    @PostMapping("/{courseId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LessonView> addLesson(@PathVariable Long courseId, @Valid @RequestBody WriteLesson request,
            @AuthenticationPrincipal CustomUserDetails actor) {
        return ApiResponse.success("Lesson created", service.addLesson(courseId, request, actor));
    }

    @PostMapping("/{courseId}/permissions")
    public ApiResponse<PermissionView> assign(@PathVariable Long courseId, @Valid @RequestBody AssignCourse request,
            @AuthenticationPrincipal CustomUserDetails actor) {
        return ApiResponse.success("Course access granted", service.assign(courseId, request.targetUserId(), actor));
    }

    @DeleteMapping("/{courseId}/permissions/{targetUserId}")
    public ApiResponse<Void> revoke(@PathVariable Long courseId, @PathVariable Long targetUserId,
            @AuthenticationPrincipal CustomUserDetails actor) {
        service.revoke(courseId, targetUserId, actor);
        return ApiResponse.success("Course access revoked");
    }

    @PutMapping("/mentors/{mentorId}/ventures/{ventureId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<Void> assignMentor(@PathVariable Long mentorId, @PathVariable Long ventureId,
            @AuthenticationPrincipal CustomUserDetails actor) {
        service.setMentorship(mentorId, ventureId, true, actor);
        return ApiResponse.success("Mentor assigned to venture");
    }

    @DeleteMapping("/mentors/{mentorId}/ventures/{ventureId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<Void> removeMentor(@PathVariable Long mentorId, @PathVariable Long ventureId,
            @AuthenticationPrincipal CustomUserDetails actor) {
        service.setMentorship(mentorId, ventureId, false, actor);
        return ApiResponse.success("Mentor removed from venture");
    }
}
