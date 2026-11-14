package com.vis.incubator.modules.cms.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response returned after a CMS image is uploaded and validated.
 */
public record UploadImageResponse(
        @JsonProperty("url") String url,
        @JsonProperty("file_name") String fileName,
        @JsonProperty("size_bytes") long sizeBytes,
        @JsonProperty("content_type") String contentType
) {
}

