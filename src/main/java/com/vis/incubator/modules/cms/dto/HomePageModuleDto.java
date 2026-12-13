package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

/**
 * Data Transfer Object representing an individual module within the Home Page.
 * Holds the loading strategy ("eager" for above-the-fold, "lazy" for below-the-fold)
 * and extensible module content.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HomePageModuleDto {

    @JsonProperty("type")
    @NotBlank(message = "Module type is required")
    private String type;

    @JsonProperty("order")
    @Min(value = 1, message = "Module order must be at least 1")
    private int order;

    @JsonProperty("loading_strategy")
    @Pattern(regexp = "^(?i)(eager|lazy)$", message = "Loading strategy must be 'eager' or 'lazy'")
    private String loadingStrategy = "lazy";

    @JsonProperty("content")
    @NotNull(message = "Module content cannot be null")
    private Map<String, Object> content;

    public HomePageModuleDto() {
    }

    public HomePageModuleDto(String type, int order, String loadingStrategy, Map<String, Object> content) {
        this.type = type;
        this.order = order;
        this.loadingStrategy = (loadingStrategy != null && !loadingStrategy.isBlank()) ? loadingStrategy.toLowerCase() : "lazy";
        this.content = content;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getOrder() {
        return order;
    }

    public void setOrder(int order) {
        this.order = order;
    }

    public String getLoadingStrategy() {
        return loadingStrategy;
    }

    public void setLoadingStrategy(String loadingStrategy) {
        this.loadingStrategy = (loadingStrategy != null && !loadingStrategy.isBlank()) ? loadingStrategy.toLowerCase() : "lazy";
    }

    public Map<String, Object> getContent() {
        return content;
    }

    public void setContent(Map<String, Object> content) {
        this.content = content;
    }
}

