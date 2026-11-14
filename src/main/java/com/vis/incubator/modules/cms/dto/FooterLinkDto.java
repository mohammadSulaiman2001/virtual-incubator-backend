package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class FooterLinkDto {

    private String label;
    private String url;
    private String slug;

    public FooterLinkDto() {
    }

    public FooterLinkDto(String label, String url, String slug) {
        this.label = label;
        this.url = url;
        this.slug = slug;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }
}

