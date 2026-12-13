package com.vis.incubator.modules.courses.service;

import com.vis.incubator.common.exception.AppException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.common.security.CustomUserDetails;
import com.vis.incubator.modules.courses.model.*;
import com.vis.incubator.modules.courses.repository.*;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CourseAccessService {
    private final UserRepository users;
    private final StaffUserRepository staff;
    private final CourseAccessPermissionRepository permissions;

    // Re-read account status: the existing JWT filter does not reject disabled accounts.
    public CustomUserDetails current(CustomUserDetails principal) {
        if (principal == null) return null;
        CustomUserDetails current = "STAFF".equals(principal.getRealm())
                ? staff.findById(principal.getId()).map(CustomUserDetails::new).orElseThrow(this::denied)
                : users.findById(principal.getId()).map(CustomUserDetails::new).orElseThrow(this::denied);
        if (!current.isEnabled()) throw denied();
        return current;
    }

    public boolean global(CustomUserDetails actor) {
        return actor != null && "STAFF".equals(actor.getRealm())
                && (actor.getRole() == Role.ADMIN || actor.getRole() == Role.MANAGER);
    }

    public boolean mentor(CustomUserDetails actor) {
        return actor != null && "ECOSYSTEM".equals(actor.getRealm()) && actor.getRole() == Role.MENTOR;
    }

    public boolean learner(CustomUserDetails actor) {
        return actor != null && "ECOSYSTEM".equals(actor.getRealm())
                && (actor.getRole() == Role.LEARNER || actor.getRole() == Role.VENTURE);
    }

    public boolean manages(Course course, CustomUserDetails actor) {
        return global(actor) || (mentor(actor) && course.getCreatedBy().getRealm().equals(actor.getRealm())
                && course.getCreatedBy().getId().equals(actor.getId()));
    }

    public void requireManager(Course course, CustomUserDetails actor) {
        if (!manages(course, actor)) throw denied();
    }

    public void requireCreator(CustomUserDetails actor) {
        if (!global(actor) && !mentor(actor)) throw denied();
    }

    public void requireLearner(CustomUserDetails actor) {
        if (actor == null) throw new AppException("Authentication required", HttpStatus.UNAUTHORIZED);
        if (!learner(actor)) throw denied();
    }

    public void requireVisible(Course course, CustomUserDetails actor) {
        if (manages(course, actor)) return;
        boolean visible = course.isPublished() && (course.getVisibilityLevel() == VisibilityLevel.PUBLIC
                || (learner(actor) && permissions.existsByCourseIdAndTargetUserId(course.getId(), actor.getId())));
        if (!visible) throw new ResourceNotFoundException("Course not found");
    }

    public CourseActor auditActor(CustomUserDetails actor) {
        return "STAFF".equals(actor.getRealm()) ? CourseActor.staff(staff.getReferenceById(actor.getId()))
                : CourseActor.ecosystem(users.getReferenceById(actor.getId()));
    }

    private AccessDeniedException denied() { return new AccessDeniedException("Course access denied"); }
}
