package com.vis.incubator.modules.courses.model;

import com.vis.incubator.modules.user.model.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Check;
import java.time.Instant;

@Entity
@Table(name = "user_course_enrollments", uniqueConstraints = @UniqueConstraint(name = "uk_user_course_enrollment", columnNames = {"user_id", "course_id"}))
@Check(constraints = "progress_percentage between 0 and 100")
@Getter @Setter
public class CourseEnrollment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;
    @Column(name = "progress_percentage", nullable = false)
    private int progressPercentage;
    @Column(nullable = false)
    private boolean completed;
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    private PaymentStatus paymentStatus = PaymentStatus.FREE;
    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private Instant enrolledAt;
    @Column(name = "last_accessed_at", nullable = false)
    private Instant lastAccessedAt;
    @PrePersist
    void create() { enrolledAt = lastAccessedAt = Instant.now(); }
}
