package com.vis.incubator.modules.courses.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "courses", indexes = @Index(name = "idx_course_discovery", columnList = "published,visibility_level,category"))
@Check(constraints = "((created_by_user_id is null) <> (created_by_staff_user_id is null)) and price >= 0")
@Getter @Setter
public class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String title;
    @Column(nullable = false, unique = true, length = 180)
    private String slug;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(name = "instructor_name", length = 150)
    private String instructorName;
    @Column(name = "thumbnail_url", length = 2048)
    private String thumbnailUrl;
    @Column(length = 100)
    private String category;
    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean published;
    @Column(name = "is_paid", nullable = false)
    @ColumnDefault("false")
    private boolean paid = false;
    @Column(nullable = false, precision = 12, scale = 2)
    @ColumnDefault("0.00")
    private BigDecimal price = BigDecimal.ZERO;
    @Column(nullable = false, length = 3)
    @ColumnDefault("'USD'")
    private String currency = "USD";
    @Enumerated(EnumType.STRING)
    @Column(name = "visibility_level", nullable = false, length = 20)
    @ColumnDefault("'PUBLIC'")
    private VisibilityLevel visibilityLevel = VisibilityLevel.PUBLIC;
    @Embedded
    @AssociationOverrides({
        @AssociationOverride(name = "user", joinColumns = @JoinColumn(name = "created_by_user_id")),
        @AssociationOverride(name = "staffUser", joinColumns = @JoinColumn(name = "created_by_staff_user_id"))
    })
    private CourseActor createdBy;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @PrePersist
    void create() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate
    void update() { updatedAt = Instant.now(); }
}
