package com.vis.incubator.modules.courses.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "course_lesson_progress", uniqueConstraints = @UniqueConstraint(name = "uk_enrollment_lesson", columnNames = {"enrollment_id", "lesson_id"}))
@Check(constraints = "completion_percentage between 0 and 100")
@Getter @Setter
public class LessonProgress {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private CourseEnrollment enrollment;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private CourseLesson lesson;
    @Column(name = "completion_percentage", nullable = false)
    private int completionPercentage;
}
