package com.vis.incubator.modules.venture.model;

import com.vis.incubator.modules.user.model.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "venture_employee_invitations", indexes = {
        @Index(name = "idx_invite_token", columnList = "invitation_token"),
        @Index(name = "idx_invite_email", columnList = "email"),
        @Index(name = "idx_invite_venture", columnList = "venture_user_id")
})
public class VentureEmployeeInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venture_user_id", nullable = false)
    private User venture;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "job_title", nullable = false, length = 100)
    private String jobTitle;

    @Column(name = "invitation_token", nullable = false, unique = true, length = 100)
    private String invitationToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    public VentureEmployeeInvitation() {
    }

    public VentureEmployeeInvitation(User venture, String email, String jobTitle, String invitationToken, Instant expiresAt) {
        this.venture = venture;
        this.email = email;
        this.jobTitle = jobTitle;
        this.invitationToken = invitationToken;
        this.expiresAt = expiresAt;
        this.status = InvitationStatus.PENDING;
    }

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.status == null) {
            this.status = InvitationStatus.PENDING;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getVenture() {
        return venture;
    }

    public void setVenture(User venture) {
        this.venture = venture;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public String getInvitationToken() {
        return invitationToken;
    }

    public void setInvitationToken(String invitationToken) {
        this.invitationToken = invitationToken;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public void setStatus(InvitationStatus status) {
        this.status = status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }

    public void setAcceptedAt(Instant acceptedAt) {
        this.acceptedAt = acceptedAt;
    }
}

