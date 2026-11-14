package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class FooterConfigDto {

    private String language;

    @JsonProperty("company_brief")
    @NotBlank(message = "Company brief is required")
    private String companyBrief;

    @JsonProperty("support_links")
    @NotNull(message = "Support links cannot be null")
    private List<FooterLinkDto> supportLinks = new ArrayList<>();

    @JsonProperty("contact_us")
    @NotNull(message = "Contact Us details cannot be null")
    private FooterContactUsDto contactUs;

    @JsonProperty("copyright_text")
    @NotBlank(message = "Copyright text is required")
    private String copyrightText;

    @JsonProperty("updated_at")
    private Instant updatedAt;

    public FooterConfigDto() {
    }

    public FooterConfigDto(String language,
                           String companyBrief,
                           List<FooterLinkDto> supportLinks,
                           FooterContactUsDto contactUs,
                           String copyrightText) {
        this.language = language;
        this.companyBrief = companyBrief;
        this.supportLinks = supportLinks != null ? supportLinks : new ArrayList<>();
        this.contactUs = contactUs;
        this.copyrightText = copyrightText;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getCompanyBrief() {
        return companyBrief;
    }

    public void setCompanyBrief(String companyBrief) {
        this.companyBrief = companyBrief;
    }

    public List<FooterLinkDto> getSupportLinks() {
        return supportLinks;
    }

    public void setSupportLinks(List<FooterLinkDto> supportLinks) {
        this.supportLinks = supportLinks != null ? supportLinks : new ArrayList<>();
    }

    public FooterContactUsDto getContactUs() {
        return contactUs;
    }

    public void setContactUs(FooterContactUsDto contactUs) {
        this.contactUs = contactUs;
    }

    public String getCopyrightText() {
        return copyrightText;
    }

    public void setCopyrightText(String copyrightText) {
        this.copyrightText = copyrightText;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}

