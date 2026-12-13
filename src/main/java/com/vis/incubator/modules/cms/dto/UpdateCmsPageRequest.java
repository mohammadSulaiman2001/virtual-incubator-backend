package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UpdateCmsPageRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 255, message = "Title cannot exceed 255 characters")
    private String title;

    @NotNull(message = "Content cannot be null")
    private Object content;

    @JsonProperty("is_published")
    private Boolean isPublished = true;

    private String language;

    public UpdateCmsPageRequest() {
    }

    public UpdateCmsPageRequest(String title, Object content, Boolean isPublished, String language) {
        this.title = title;
        this.content = content;
        this.isPublished = isPublished;
        this.language = language;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Object getContent() {
        return content;
    }

    public void setContent(Object content) {
        this.content = content;
    }

    public Boolean getIsPublished() {
        return isPublished != null ? isPublished : true;
    }

    public void setIsPublished(Boolean isPublished) {
        this.isPublished = isPublished;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }
}

