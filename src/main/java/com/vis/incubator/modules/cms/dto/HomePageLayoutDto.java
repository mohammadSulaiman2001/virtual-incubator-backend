package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.ArrayList;
import java.util.List;

/**
 * Data Transfer Object representing the CMS-driven Home Page Layout.
 * Mirrors the exact JSON layout specifications including versioning and lazy loading strategy.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HomePageLayoutDto {

    @JsonProperty("layout_version")
    @NotBlank(message = "Layout version is required")
    private String layoutVersion;

    @JsonProperty("language")
    private String language;

    @JsonProperty("modules")
    @NotEmpty(message = "At least one module must be defined")
    @Valid
    private List<HomePageModuleDto> modules = new ArrayList<>();

    public HomePageLayoutDto() {
    }

    public HomePageLayoutDto(String layoutVersion, List<HomePageModuleDto> modules) {
        this.layoutVersion = layoutVersion;
        this.modules = modules;
    }

    public HomePageLayoutDto(String layoutVersion, String language, List<HomePageModuleDto> modules) {
        this.layoutVersion = layoutVersion;
        this.language = language;
        this.modules = modules;
    }

    public String getLayoutVersion() {
        return layoutVersion;
    }

    public void setLayoutVersion(String layoutVersion) {
        this.layoutVersion = layoutVersion;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public List<HomePageModuleDto> getModules() {
        return modules;
    }

    public void setModules(List<HomePageModuleDto> modules) {
        this.modules = modules;
    }
}

