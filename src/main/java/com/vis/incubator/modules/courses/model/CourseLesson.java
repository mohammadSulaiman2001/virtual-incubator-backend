package com.vis.incubator.modules.courses.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "course_lessons", uniqueConstraints = @UniqueConstraint(name = "uk_course_lesson_sequence", columnNames = {"course_id", "sequence_order"}))
@Getter @Setter
public class CourseLesson {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;
    @Column(nullable = false, length = 150)
    private String title;
    @Column(name = "sequence_order", nullable = false)
    private int sequenceOrder;
    /** Private S3 object URI; never returned directly to clients. */
    @Column(name = "video_url", nullable = false, length = 2048)
    private String videoUrl;
    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @PrePersist
    void create() { createdAt = Instant.now(); }
}
