package com.vis.incubator.modules.courses.model;

import com.vis.incubator.modules.user.model.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "mentor_venture_assignments", uniqueConstraints = @UniqueConstraint(name = "uk_mentor_venture", columnNames = {"mentor_user_id", "venture_user_id"}))
@Getter @Setter
public class MentorVentureAssignment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentor_user_id", nullable = false)
    private User mentor;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venture_user_id", nullable = false)
    private User venture;
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;
    @PrePersist
    void create() { assignedAt = Instant.now(); }
}
