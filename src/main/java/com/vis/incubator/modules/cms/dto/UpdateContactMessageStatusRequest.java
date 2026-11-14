package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vis.incubator.modules.cms.model.ContactMessageStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UpdateContactMessageStatusRequest {

    @NotNull(message = "Status is required")
    private ContactMessageStatus status;

    @Size(max = 2000, message = "Admin notes cannot exceed 2000 characters")
    @JsonProperty("admin_notes")
    private String adminNotes;

    public UpdateContactMessageStatusRequest() {
    }

    public UpdateContactMessageStatusRequest(ContactMessageStatus status, String adminNotes) {
        this.status = status;
        this.adminNotes = adminNotes;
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
}

