package com.vis.incubator.modules.courses.service;

import com.vis.incubator.common.exception.*;
import com.vis.incubator.common.security.CustomUserDetails;
import com.vis.incubator.modules.courses.dto.CourseDtos.*;
import com.vis.incubator.modules.courses.model.*;
import com.vis.incubator.modules.courses.repository.*;
import com.vis.incubator.modules.user.model.*;
import com.vis.incubator.modules.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {
    private final CourseRepository courses;
    private final CourseLessonRepository lessons;
    private final CourseAccessPermissionRepository permissions;
    private final CourseEnrollmentRepository enrollments;
    private final LessonProgressRepository progress;
    private final MentorVentureAssignmentRepository mentorships;
    private final UserRepository users;
    private final CourseAccessService access;
    private final CourseVideoService videos;

    public Page<CourseView> list(CustomUserDetails principal, String category, int page, int size) {
        CustomUserDetails actor = access.current(principal);
        if (page < 0 || size < 1 || size > 100) throw new AppException("page must be >= 0 and size must be 1..100");
        return courses.findAll((root, query, cb) -> {
            Predicate visible = cb.equal(root.get("visibilityLevel"), VisibilityLevel.PUBLIC);
            if (access.learner(actor)) {
                var assignment = query.subquery(Long.class);
                var permission = assignment.from(CourseAccessPermission.class);
                assignment.select(permission.get("id")).where(
                        cb.equal(permission.get("course").get("id"), root.get("id")),
                        cb.equal(permission.get("targetUser").get("id"), actor.getId()));
                visible = cb.or(visible, cb.exists(assignment));
            }
            visible = cb.and(cb.isTrue(root.get("published")), visible);
            if (access.global(actor)) visible = cb.conjunction();
            else if (access.mentor(actor)) visible = cb.or(visible,
                    cb.equal(root.get("createdBy").get("user").get("id"), actor.getId()));
            if (category != null && !category.isBlank()) visible = cb.and(visible,
                    cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            return visible;
        }, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"))))
                .map(this::view);
    }

    @Transactional
    public CourseDetail detail(String slug, CustomUserDetails principal) {
        CustomUserDetails actor = access.current(principal);
        Course course = courses.lockBySlug(slug).orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        access.requireVisible(course, actor);
        CourseEnrollment enrollment = access.learner(actor)
                ? enrollments.findByCourseIdAndUserId(course.getId(), actor.getId()).orElse(null) : null;
        boolean unlocked = access.manages(course, actor) || cleared(course, enrollment);
        if (enrollment != null && unlocked) enrollment.setLastAccessedAt(Instant.now());
        List<LessonView> content = lessons.findByCourseIdOrderBySequenceOrderAsc(course.getId()).stream()
                .map(lesson -> lessonView(lesson, unlocked)).toList();
        return new CourseDetail(view(course), content, unlocked, enrollment == null ? null : enrollmentView(enrollment));
    }

    @Transactional
    public CourseView create(WriteCourse request, CustomUserDetails principal) {
        CustomUserDetails actor = access.current(principal);
        access.requireCreator(actor);
        validateCourse(request, actor);
        if (courses.existsBySlug(request.slug())) throw new ConflictException("Course slug already exists");
        Course course = new Course();
        apply(course, request);
        course.setCreatedBy(access.auditActor(actor));
        courses.saveAndFlush(course);
        if (request.lessons() != null) {
            Set<Integer> sequences = new HashSet<>();
            for (WriteLesson lesson : request.lessons()) {
                if (!sequences.add(lesson.sequenceOrder())) throw new AppException("Lesson sequence_order must be unique within a course");
                saveLesson(course, lesson);
            }
        }
        return view(course);
    }

    @Transactional
    public CourseView update(Long id, WriteCourse request, CustomUserDetails principal) {
        CustomUserDetails actor = access.current(principal);
        Course course = locked(id);
        access.requireManager(course, actor);
        validateCourse(request, actor);
        if (request.lessons() != null && !request.lessons().isEmpty()) {
            throw new AppException("Use the lessons endpoint to add lessons; course updates accept metadata only");
        }
        if (!course.getSlug().equals(request.slug()) && courses.existsBySlug(request.slug())) {
            throw new ConflictException("Course slug already exists");
        }
        apply(course, request);
        courses.flush();
        return view(course);
    }

    @Transactional
    public LessonView addLesson(Long id, WriteLesson request, CustomUserDetails principal) {
        CustomUserDetails actor = access.current(principal);
        Course course = locked(id);
        access.requireManager(course, actor);
        if (lessons.existsByCourseIdAndSequenceOrder(id, request.sequenceOrder())) {
            throw new ConflictException("Lesson sequence_order already exists");
        }
        CourseLesson lesson = saveLesson(course, request);
        // Adding a lesson changes the denominator, including for previously completed enrollments.
        enrollments.findByCourseId(id).forEach(this::recalculate);
        return lessonView(lesson, false);
    }

    @Transactional
    public PermissionView assign(Long courseId, Long targetId, CustomUserDetails principal) {
        CustomUserDetails actor = access.current(principal);
        Course course = locked(courseId);
        access.requireManager(course, actor);
        if (course.getVisibilityLevel() == VisibilityLevel.PUBLIC) throw new AppException("Public courses do not need assignments");
        User target = activeTarget(targetId);
        if (access.mentor(actor) && target.getRole() == Role.VENTURE
                && !mentorships.existsByMentorIdAndVentureId(actor.getId(), targetId)) {
            throw new AccessDeniedException("Mentors can only assign their mentored ventures");
        }
        CourseAccessPermission permission = permissions.findByCourseIdAndTargetUserId(courseId, targetId).orElseGet(() -> {
            CourseAccessPermission created = new CourseAccessPermission();
            created.setCourse(course);
            created.setTargetUser(target);
            return created;
        });
        permission.setAssignedBy(access.auditActor(actor));
        permission.setAssignedAt(Instant.now());
        permissions.saveAndFlush(permission);
        return new PermissionView(permission.getId(), courseId, targetId, permission.getAssignedBy().getId(),
                permission.getAssignedBy().getRealm(), permission.getAssignedAt());
    }

    @Transactional
    public void revoke(Long courseId, Long targetId, CustomUserDetails principal) {
        CustomUserDetails actor = access.current(principal);
        Course course = locked(courseId);
        access.requireManager(course, actor);
        permissions.deleteByCourseIdAndTargetUserId(courseId, targetId);
    }

    @Transactional
    public EnrollmentView enroll(Long courseId, CustomUserDetails principal) {
        CustomUserDetails actor = access.current(principal);
        access.requireLearner(actor);
        Course course = locked(courseId);
        access.requireVisible(course, actor);
        CourseEnrollment enrollment = enrollments.findByCourseIdAndUserId(courseId, actor.getId()).orElseGet(() -> {
            CourseEnrollment created = new CourseEnrollment();
            created.setUser(users.getReferenceById(actor.getId()));
            created.setCourse(course);
            created.setPaymentStatus(course.isPaid() ? PaymentStatus.PENDING_PAYMENT : PaymentStatus.FREE);
            return created;
        });
        if (course.isPaid() && enrollment.getPaymentStatus() == PaymentStatus.FREE) {
            enrollment.setPaymentStatus(PaymentStatus.PENDING_PAYMENT);
        } else if (!course.isPaid() && enrollment.getPaymentStatus() == PaymentStatus.PENDING_PAYMENT) {
            enrollment.setPaymentStatus(PaymentStatus.FREE);
        }
        enrollment.setLastAccessedAt(Instant.now());
        enrollments.saveAndFlush(enrollment);
        return enrollmentView(enrollment);
    }

    @Transactional
    public ProgressView updateProgress(Long lessonId, int percentage, CustomUserDetails principal) {
        CustomUserDetails actor = access.current(principal);
        access.requireLearner(actor);
        if (percentage < 0 || percentage > 100) throw new AppException("completion_percentage must be 0..100");
        CourseLesson lesson = lessons.findById(lessonId).orElseThrow(() -> new ResourceNotFoundException("Lesson not found"));
        Course course = locked(lesson.getCourse().getId());
        access.requireVisible(course, actor);
        CourseEnrollment enrollment = enrollments.findByCourseIdAndUserId(course.getId(), actor.getId())
                .orElseThrow(() -> new AccessDeniedException("Enroll before updating progress"));
        if (!cleared(course, enrollment)) throw new AppException("Payment required", HttpStatus.PAYMENT_REQUIRED);
        LessonProgress state = progress.findByEnrollmentIdAndLessonId(enrollment.getId(), lessonId).orElseGet(() -> {
            LessonProgress created = new LessonProgress();
            created.setEnrollment(enrollment);
            created.setLesson(lesson);
            return created;
        });
        state.setCompletionPercentage(percentage);
        progress.saveAndFlush(state);
        recalculate(enrollment);
        enrollment.setLastAccessedAt(Instant.now());
        return new ProgressView(lessonId, percentage, enrollmentView(enrollment));
    }

    @Transactional
    public void setMentorship(Long mentorId, Long ventureId, boolean assigned, CustomUserDetails principal) {
        CustomUserDetails actor = access.current(principal);
        if (!access.global(actor)) throw new AccessDeniedException("Only staff can manage mentor-venture relationships");
        User mentor = users.findById(mentorId).orElseThrow(() -> new ResourceNotFoundException("Mentor not found"));
        User venture = users.findById(ventureId).orElseThrow(() -> new ResourceNotFoundException("Venture not found"));
        if (mentor.getRole() != Role.MENTOR || venture.getRole() != Role.VENTURE) {
            throw new AppException("Expected a MENTOR and a VENTURE");
        }
        if (!assigned) mentorships.deleteByMentorIdAndVentureId(mentorId, ventureId);
        else if (!mentorships.existsByMentorIdAndVentureId(mentorId, ventureId)) {
            if (mentor.getStatus() != AccountStatus.ACTIVE || venture.getStatus() != AccountStatus.ACTIVE) {
                throw new AppException("Mentor and venture must be active");
            }
            MentorVentureAssignment assignment = new MentorVentureAssignment();
            assignment.setMentor(mentor);
            assignment.setVenture(venture);
            mentorships.saveAndFlush(assignment);
        }
    }

    private void recalculate(CourseEnrollment enrollment) {
        long total = lessons.countByCourseId(enrollment.getCourse().getId());
        long sum = progress.findByEnrollmentId(enrollment.getId()).stream()
                .mapToLong(LessonProgress::getCompletionPercentage).sum();
        enrollment.setProgressPercentage(total == 0 ? 0 : (int) (sum / total));
        enrollment.setCompleted(total > 0 && sum == total * 100);
    }

    private boolean cleared(Course course, CourseEnrollment enrollment) {
        return enrollment != null && (enrollment.getPaymentStatus() == PaymentStatus.PAID
                || (!course.isPaid() && enrollment.getPaymentStatus() == PaymentStatus.FREE));
    }

    private User activeTarget(Long id) {
        User user = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Target user not found"));
        if ((user.getRole() != Role.LEARNER && user.getRole() != Role.VENTURE) || user.getStatus() != AccountStatus.ACTIVE) {
            throw new AppException("Course assignments require an active LEARNER or VENTURE");
        }
        return user;
    }

    private Course locked(Long id) {
        return courses.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }

    private void validateCourse(WriteCourse request, CustomUserDetails actor) {
        if (access.mentor(actor) && request.visibilityLevel() == VisibilityLevel.PUBLIC) {
            throw new AccessDeniedException("Mentors may create or manage only RESTRICTED or PRIVATE courses");
        }
        BigDecimal price = request.price() == null ? BigDecimal.ZERO : request.price();
        if ((request.isPaid() && price.signum() <= 0) || (!request.isPaid() && price.signum() != 0)) {
            throw new AppException("Paid courses require a positive price; free courses require a zero price");
        }
        try { Currency.getInstance(request.currency() == null ? "USD" : request.currency()); }
        catch (IllegalArgumentException ex) { throw new AppException("currency must be an ISO 4217 currency code"); }
    }

    private void apply(Course course, WriteCourse request) {
        course.setTitle(request.title().trim());
        course.setSlug(request.slug());
        course.setDescription(request.description());
        course.setInstructorName(request.instructorName());
        course.setThumbnailUrl(request.thumbnailUrl());
        course.setCategory(request.category() == null ? null : request.category().trim());
        course.setPublished(request.published());
        course.setPaid(request.isPaid());
        course.setPrice(request.price() == null ? BigDecimal.ZERO : request.price());
        course.setCurrency(request.currency() == null ? "USD" : request.currency());
        course.setVisibilityLevel(request.visibilityLevel());
    }

    private CourseLesson saveLesson(Course course, WriteLesson request) {
        videos.validate(request.videoUrl());
        CourseLesson lesson = new CourseLesson();
        lesson.setCourse(course);
        lesson.setTitle(request.title().trim());
        lesson.setSequenceOrder(request.sequenceOrder());
        lesson.setVideoUrl(request.videoUrl());
        lesson.setDurationMinutes(request.durationMinutes());
        return lessons.saveAndFlush(lesson);
    }

    private CourseView view(Course course) {
        return new CourseView(course.getId(), course.getTitle(), course.getSlug(), course.getDescription(),
                course.getInstructorName(), course.getThumbnailUrl(), course.getCategory(), course.isPublished(),
                course.isPaid(), course.getPrice(), course.getCurrency(), course.getVisibilityLevel(),
                course.getCreatedBy().getId(), course.getCreatedBy().getRealm(), course.getCreatedAt(), course.getUpdatedAt());
    }

    private LessonView lessonView(CourseLesson lesson, boolean unlocked) {
        return new LessonView(lesson.getId(), lesson.getTitle(), lesson.getSequenceOrder(),
                unlocked ? videos.playbackUrl(lesson.getVideoUrl()) : null, lesson.getDurationMinutes(), lesson.getCreatedAt());
    }

    private EnrollmentView enrollmentView(CourseEnrollment enrollment) {
        return new EnrollmentView(enrollment.getId(), enrollment.getUser().getId(), enrollment.getCourse().getId(),
                enrollment.getProgressPercentage(), enrollment.isCompleted(), enrollment.getPaymentStatus(),
                enrollment.getEnrolledAt(), enrollment.getLastAccessedAt());
    }
}
