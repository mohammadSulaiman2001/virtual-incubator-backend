package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class FooterSocialLinkDto {

    private String platform;
    private String url;
    private String icon;

    public FooterSocialLinkDto() {
    }

    public FooterSocialLinkDto(String platform, String url, String icon) {
        this.platform = platform;
        this.url = url;
        this.icon = icon;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }
}

