package com.vis.incubator.modules.courses.repository;

import com.vis.incubator.modules.courses.model.CourseAccessPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CourseAccessPermissionRepository extends JpaRepository<CourseAccessPermission, Long> {
    boolean existsByCourseIdAndTargetUserId(Long courseId, Long targetUserId);
    Optional<CourseAccessPermission> findByCourseIdAndTargetUserId(Long courseId, Long targetUserId);
    void deleteByCourseIdAndTargetUserId(Long courseId, Long targetUserId);
}
