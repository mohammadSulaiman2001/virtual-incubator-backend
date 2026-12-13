package com.vis.incubator.modules.courses.repository;

import com.vis.incubator.modules.courses.model.CourseLesson;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CourseLessonRepository extends JpaRepository<CourseLesson, Long> {
    List<CourseLesson> findByCourseIdOrderBySequenceOrderAsc(Long courseId);
    long countByCourseId(Long courseId);
    boolean existsByCourseIdAndSequenceOrder(Long courseId, int sequenceOrder);
}
