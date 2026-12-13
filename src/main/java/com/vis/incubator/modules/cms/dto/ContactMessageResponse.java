package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.vis.incubator.modules.cms.model.ContactMessage;
import com.vis.incubator.modules.cms.model.ContactMessageStatus;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ContactMessageResponse {

    private Long id;

    @JsonProperty("full_name")
    private String fullName;

    private String email;

    @JsonProperty("phone_number")
    private String phoneNumber;

    private String subject;
    private String message;
    private ContactMessageStatus status;

    @JsonProperty("admin_notes")
    private String adminNotes;

    @JsonProperty("handled_by")
    private String handledBy;

    @JsonProperty("created_at")
    private Instant createdAt;

    @JsonProperty("updated_at")
    private Instant updatedAt;

    public ContactMessageResponse() {
    }

    public ContactMessageResponse(Long id,
                                  String fullName,
                                  String email,
                                  String phoneNumber,
                                  String subject,
                                  String message,
                                  ContactMessageStatus status,
                                  String adminNotes,
                                  String handledBy,
                                  Instant createdAt,
                                  Instant updatedAt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.subject = subject;
        this.message = message;
        this.status = status;
        this.adminNotes = adminNotes;
        this.handledBy = handledBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static ContactMessageResponse fromEntity(ContactMessage entity) {
        if (entity == null) {
            return null;
        }
        return new ContactMessageResponse(
                entity.getId(),
                entity.getFullName(),
                entity.getEmail(),
                entity.getPhoneNumber(),
                entity.getSubject(),
                entity.getMessage(),
                entity.getStatus(),
                entity.getAdminNotes(),
                entity.getHandledBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public ContactMessageStatus getStatus() {
        return status;
    }

    public void setStatus(ContactMessageStatus status) {
        this.status = status;
    }

    public String getAdminNotes() {
        return adminNotes;
    }

    public void setAdminNotes(String adminNotes) {
        this.adminNotes = adminNotes;
    }

    public String getHandledBy() {
        return handledBy;
    }

    public void setHandledBy(String handledBy) {
        this.handledBy = handledBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}

