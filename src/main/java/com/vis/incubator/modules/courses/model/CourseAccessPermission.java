package com.vis.incubator.modules.courses.model;

import com.vis.incubator.modules.user.model.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Check;
import java.time.Instant;

@Entity
@Table(name = "course_access_permissions", uniqueConstraints = @UniqueConstraint(name = "uk_course_target", columnNames = {"course_id", "target_user_id"}),
       indexes = @Index(name = "idx_permission_target", columnList = "target_user_id,course_id"))
@Check(constraints = "(assigned_by_user_id is null) <> (assigned_by_staff_user_id is null)")
@Getter @Setter
public class CourseAccessPermission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_user_id", nullable = false)
    private User targetUser;
    @Embedded
    @AssociationOverrides({
        @AssociationOverride(name = "user", joinColumns = @JoinColumn(name = "assigned_by_user_id")),
        @AssociationOverride(name = "staffUser", joinColumns = @JoinColumn(name = "assigned_by_staff_user_id"))
    })
    private CourseActor assignedBy;
    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;
    @PrePersist
    void create() { if (assignedAt == null) assignedAt = Instant.now(); }
}
