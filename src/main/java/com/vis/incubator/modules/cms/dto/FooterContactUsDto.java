package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class FooterContactUsDto {

    private String email;
    private String phone;
    private String address;

    @JsonProperty("social_links")
    private List<FooterSocialLinkDto> socialLinks = new ArrayList<>();

    public FooterContactUsDto() {
    }

    public FooterContactUsDto(String email, String phone, String address, List<FooterSocialLinkDto> socialLinks) {
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.socialLinks = socialLinks != null ? socialLinks : new ArrayList<>();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public List<FooterSocialLinkDto> getSocialLinks() {
        return socialLinks;
    }

    public void setSocialLinks(List<FooterSocialLinkDto> socialLinks) {
        this.socialLinks = socialLinks != null ? socialLinks : new ArrayList<>();
    }
}

