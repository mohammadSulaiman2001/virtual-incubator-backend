package com.vis.incubator.modules.cms.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.common.exception.AppException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.modules.cms.dto.FooterConfigDto;
import com.vis.incubator.modules.cms.model.FooterConfig;
import com.vis.incubator.modules.cms.repository.FooterConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class FooterCmsServiceImpl implements FooterCmsService {

    private static final Logger log = LoggerFactory.getLogger(FooterCmsServiceImpl.class);

    private final FooterConfigRepository footerConfigRepository;
    private final ObjectMapper objectMapper;

    public FooterCmsServiceImpl(FooterConfigRepository footerConfigRepository,
                                 ObjectMapper objectMapper) {
        this.footerConfigRepository = footerConfigRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "footerConfig", key = "#acceptLanguage + '_' + #queryLang")
    public FooterConfigDto getFooter(String acceptLanguage, String queryLang) {
        String targetLang = resolveLanguageCode(acceptLanguage, queryLang);
        log.debug("Fetching global footer config for language: {}", targetLang);

        FooterConfig footerConfig = footerConfigRepository.findByLanguageCodeAndActiveTrue(targetLang)
                .orElseGet(() -> {
                    if (!"en".equalsIgnoreCase(targetLang)) {
                        log.info("Footer for language '{}' not found, falling back to 'en'", targetLang);
                        return footerConfigRepository.findByLanguageCodeAndActiveTrue("en")
                                .orElseThrow(() -> new ResourceNotFoundException("No active global footer configuration found"));
                    }
                    throw new ResourceNotFoundException("No active global footer configuration found for language: " + targetLang);
                });

        try {
            String rawJson = footerConfig.getConfigJson();
            if (rawJson != null && rawJson.startsWith("\"") && rawJson.endsWith("\"")) {
                rawJson = objectMapper.readValue(rawJson, String.class);
            }
            FooterConfigDto dto = objectMapper.readValue(rawJson, FooterConfigDto.class);
            dto.setLanguage(footerConfig.getLanguageCode());
            dto.setUpdatedAt(footerConfig.getUpdatedAt());
            return dto;
        } catch (JsonProcessingException e) {
            log.error("Failed to parse footer config JSON from DB: {}", e.getMessage(), e);
            throw new AppException("Failed to parse footer configuration: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = "footerConfig", allEntries = true)
    public FooterConfigDto updateFooter(String acceptLanguage, String queryLang, FooterConfigDto request, String updatedBy) {
        if (request == null) {
            throw new AppException("Footer configuration payload cannot be null", HttpStatus.BAD_REQUEST);
        }

        String targetLang = resolveUpdateLanguageCode(request.getLanguage(), queryLang, acceptLanguage);
        request.setLanguage(targetLang);

        String serializedJson;
        try {
            serializedJson = objectMapper.writeValueAsString(request);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize footer configuration DTO to JSON: {}", e.getMessage(), e);
            throw new AppException("Failed to serialize footer configuration: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }

        FooterConfig footerConfig = footerConfigRepository.findByLanguageCode(targetLang)
                .orElseGet(() -> new FooterConfig(targetLang, serializedJson, true, updatedBy));

        footerConfig.setConfigJson(serializedJson);
        footerConfig.setActive(true);
        footerConfig.setUpdatedBy(updatedBy != null ? updatedBy : "ADMIN");

        FooterConfig saved = footerConfigRepository.save(footerConfig);
        log.info("Global footer configuration for language '{}' successfully updated by {}", targetLang, footerConfig.getUpdatedBy());

        request.setUpdatedAt(saved.getUpdatedAt());
        request.setLanguage(saved.getLanguageCode());
        return request;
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

