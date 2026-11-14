package com.vis.incubator.modules.cms.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.common.exception.AppException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.modules.cms.dto.CmsPageResponse;
import com.vis.incubator.modules.cms.dto.UpdateCmsPageRequest;
import com.vis.incubator.modules.cms.model.CmsPage;
import com.vis.incubator.modules.cms.repository.CmsPageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class CmsPageServiceImpl implements CmsPageService {

    private static final Logger log = LoggerFactory.getLogger(CmsPageServiceImpl.class);

    private final CmsPageRepository cmsPageRepository;
    private final ObjectMapper objectMapper;

    public CmsPageServiceImpl(CmsPageRepository cmsPageRepository, ObjectMapper objectMapper) {
        this.cmsPageRepository = cmsPageRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "cmsPages", key = "#slug + '_' + #acceptLanguage + '_' + #queryLang")
    public CmsPageResponse getPage(String slug, String acceptLanguage, String queryLang) {
        if (slug == null || slug.isBlank()) {
            throw new AppException("Page slug cannot be blank", HttpStatus.BAD_REQUEST);
        }

        String cleanSlug = slug.trim().toLowerCase(Locale.ROOT);
        String targetLang = resolveLanguageCode(acceptLanguage, queryLang);
        log.debug("Fetching support page for slug: '{}', language: '{}'", cleanSlug, targetLang);

        CmsPage page = cmsPageRepository.findBySlugAndLanguageCodeAndIsPublishedTrue(cleanSlug, targetLang)
                .orElseGet(() -> {
                    if (!"en".equalsIgnoreCase(targetLang)) {
                        log.info("Page '{}' for language '{}' not found, falling back to 'en'", cleanSlug, targetLang);
                        return cmsPageRepository.findBySlugAndLanguageCodeAndIsPublishedTrue(cleanSlug, "en")
                                .orElseThrow(() -> new ResourceNotFoundException("Support page not found for slug: " + cleanSlug + " and language: " + targetLang));
                    }
                    throw new ResourceNotFoundException("Support page not found for slug: " + cleanSlug + " and language: " + targetLang);
                });

        Object parsedContent = parseContentJson(page.getContentJson());

        return new CmsPageResponse(
                page.getId(),
                page.getSlug(),
                page.getLanguageCode(),
                page.getTitle(),
                parsedContent,
                page.isPublished(),
                page.getUpdatedBy(),
                page.getCreatedAt(),
                page.getUpdatedAt()
        );
    }

    @Override
    @Transactional
    @CacheEvict(value = "cmsPages", allEntries = true)
    public CmsPageResponse updatePage(String slug, String acceptLanguage, String queryLang, UpdateCmsPageRequest request, String updatedBy) {
        if (slug == null || slug.isBlank()) {
            throw new AppException("Page slug cannot be blank", HttpStatus.BAD_REQUEST);
        }
        if (request == null) {
            throw new AppException("Update page payload cannot be null", HttpStatus.BAD_REQUEST);
        }

        String cleanSlug = slug.trim().toLowerCase(Locale.ROOT);
        String targetLang = resolveUpdateLanguageCode(request.getLanguage(), queryLang, acceptLanguage);

        String serializedContent;
        try {
            if (request.getContent() instanceof String str) {
                // If it's raw text/markdown or pre-serialized JSON
                String trimmed = str.trim();
                if ((trimmed.startsWith("{") && trimmed.endsWith("}")) || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
                    // Validate valid JSON
                    objectMapper.readTree(trimmed);
                    serializedContent = trimmed;
                } else {
                    // Plain text or markdown string
                    serializedContent = objectMapper.writeValueAsString(str);
                }
            } else {
                serializedContent = objectMapper.writeValueAsString(request.getContent());
            }
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize CMS page content to JSON: {}", e.getMessage(), e);
            throw new AppException("Failed to serialize CMS page content: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }

        CmsPage page = cmsPageRepository.findBySlugAndLanguageCode(cleanSlug, targetLang)
                .orElseGet(() -> new CmsPage(cleanSlug, targetLang, request.getTitle(), serializedContent, request.getIsPublished(), updatedBy));

        page.setTitle(request.getTitle());
        page.setContentJson(serializedContent);
        page.setPublished(request.getIsPublished());
        page.setUpdatedBy(updatedBy != null ? updatedBy : "ADMIN");

        CmsPage saved = cmsPageRepository.save(page);
        log.info("Support page '{}' for language '{}' successfully updated by {}", cleanSlug, targetLang, page.getUpdatedBy());

        Object parsedContent = parseContentJson(saved.getContentJson());

        return new CmsPageResponse(
                saved.getId(),
                saved.getSlug(),
                saved.getLanguageCode(),
                saved.getTitle(),
                parsedContent,
                saved.isPublished(),
                saved.getUpdatedBy(),
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }

    private Object parseContentJson(String contentJson) {
        if (contentJson == null || contentJson.isBlank()) {
            return "";
        }
        try {
            return objectMapper.readValue(contentJson, Object.class);
        } catch (JsonProcessingException e) {
            return contentJson;
        }
    }

    private String resolveLanguageCode(String acceptLanguage, String queryLang) {
        if (queryLang != null && !queryLang.isBlank()) {
            return queryLang.trim().toLowerCase(Locale.ROOT).startsWith("ar") ? "ar" : "en";
        }
        if (acceptLanguage != null && !acceptLanguage.isBlank()) {
            return acceptLanguage.trim().toLowerCase(Locale.ROOT).startsWith("ar") ? "ar" : "en";
        }
        return "en";
    }

    private String resolveUpdateLanguageCode(String payloadLang, String queryLang, String acceptLanguage) {
        if (payloadLang != null && !payloadLang.isBlank()) {
            return payloadLang.trim().toLowerCase(Locale.ROOT).startsWith("ar") ? "ar" : "en";
        }
        return resolveLanguageCode(acceptLanguage, queryLang);
    }
}

