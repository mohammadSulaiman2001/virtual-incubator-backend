package com.vis.incubator.modules.courses.repository;

import com.vis.incubator.modules.courses.model.CourseEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollment, Long> {
    Optional<CourseEnrollment> findByCourseIdAndUserId(Long courseId, Long userId);
    List<CourseEnrollment> findByCourseId(Long courseId);
}
