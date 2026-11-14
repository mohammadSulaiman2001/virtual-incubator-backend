package com.vis.incubator.modules.cms.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.common.exception.AppException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.modules.cms.dto.HomePageLayoutDto;
import com.vis.incubator.modules.cms.dto.HomePageModuleDto;
import com.vis.incubator.modules.cms.dto.UploadImageResponse;
import com.vis.incubator.modules.cms.model.HomeConfig;
import com.vis.incubator.modules.cms.repository.HomeConfigRepository;
import com.vis.incubator.modules.storage.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class HomeCmsServiceImpl implements HomeCmsService {

    private static final Logger log = LoggerFactory.getLogger(HomeCmsServiceImpl.class);

    private final HomeConfigRepository homeConfigRepository;
    private final FileStorageService fileStorageService;
    private final ObjectMapper objectMapper;

    public HomeCmsServiceImpl(HomeConfigRepository homeConfigRepository,
                              FileStorageService fileStorageService,
                              ObjectMapper objectMapper) {
        this.homeConfigRepository = homeConfigRepository;
        this.fileStorageService = fileStorageService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public HomePageLayoutDto getHomeLayout(String acceptLanguage, String queryLang) {
        String targetLang = resolveLanguageCode(acceptLanguage, queryLang);
        log.debug("Fetching home page layout for language: {}", targetLang);

        HomeConfig homeConfig = homeConfigRepository.findByLanguageCodeAndActiveTrue(targetLang)
                .orElseGet(() -> {
                    // Fallback to English if the requested language is not yet configured
                    if (!"en".equalsIgnoreCase(targetLang)) {
                        log.info("Language '{}' not found, falling back to 'en'", targetLang);
                        return homeConfigRepository.findByLanguageCodeAndActiveTrue("en")
                                .orElseThrow(() -> new ResourceNotFoundException("No active home page configuration found"));
                    }
                    throw new ResourceNotFoundException("No active home page configuration found for language: " + targetLang);
                });

        try {
            String rawJson = homeConfig.getLayoutJson();
            if (rawJson != null && rawJson.startsWith("\"") && rawJson.endsWith("\"")) {
                // If wrapped/escaped by certain database drivers
                rawJson = objectMapper.readValue(rawJson, String.class);
            }
            HomePageLayoutDto layoutDto = objectMapper.readValue(rawJson, HomePageLayoutDto.class);
            layoutDto.setLanguage(homeConfig.getLanguageCode());
            if (layoutDto.getModules() != null) {
                Instant now = Instant.now();
                List<HomePageModuleDto> activeModules = layoutDto.getModules().stream()
                        .filter(module -> !isModuleExpired(module, now))
                        .sorted(Comparator.comparingInt(HomePageModuleDto::getOrder))
                        .collect(Collectors.toList());
                layoutDto.setModules(activeModules);
            }
            return layoutDto;
        } catch (JsonProcessingException e) {
            log.error("Failed to parse home layout JSON from DB: {}", e.getMessage(), e);
            throw new AppException("Failed to parse home layout configuration: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    @Transactional
    public HomePageLayoutDto updateHomeLayout(String acceptLanguage, String queryLang, HomePageLayoutDto request, String updatedBy) {
        if (request == null) {
            throw new AppException("Home layout payload cannot be null", HttpStatus.BAD_REQUEST);
        }

        // Determine language priority: payload language -> query param -> Accept-Language header -> fallback "en"
        String targetLang = resolveUpdateLanguageCode(request.getLanguage(), queryLang, acceptLanguage);

        // Sanitize and validate modules
        List<HomePageModuleDto> modules = request.getModules();
        if (modules == null || modules.isEmpty()) {
            throw new AppException("Home layout must contain at least one module", HttpStatus.BAD_REQUEST);
        }

        for (HomePageModuleDto module : modules) {
            if (module.getType() == null || module.getType().isBlank()) {
                throw new AppException("Module type cannot be blank", HttpStatus.BAD_REQUEST);
            }
            if (module.getContent() == null) {
                throw new AppException("Content for module '" + module.getType() + "' cannot be null", HttpStatus.BAD_REQUEST);
            }
            String strategy = module.getLoadingStrategy();
            if (strategy == null || strategy.isBlank()) {
                module.setLoadingStrategy("lazy");
            } else {
                strategy = strategy.trim().toLowerCase(Locale.ROOT);
                if (!strategy.equals("eager") && !strategy.equals("lazy")) {
                    throw new AppException("Invalid loading_strategy '" + strategy + "' for module '" + module.getType() + "'. Allowed: 'eager', 'lazy'", HttpStatus.BAD_REQUEST);
                }
                module.setLoadingStrategy(strategy);
            }
        }

        // Sort modules by order ascending
        modules.sort(Comparator.comparingInt(HomePageModuleDto::getOrder));
        request.setModules(modules);
        request.setLanguage(targetLang);

        String jsonString;
        try {
            jsonString = objectMapper.writeValueAsString(request);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize home layout DTO to JSON: {}", e.getMessage(), e);
            throw new AppException("Failed to serialize layout payload: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }

        HomeConfig homeConfig = homeConfigRepository.findByLanguageCode(targetLang)
                .orElseGet(() -> new HomeConfig(targetLang, request.getLayoutVersion(), jsonString, true, updatedBy));

        homeConfig.setLayoutVersion(request.getLayoutVersion());
        homeConfig.setLayoutJson(jsonString);
        homeConfig.setActive(true);
        homeConfig.setUpdatedBy(updatedBy != null ? updatedBy : "ADMIN");

        HomeConfig saved = homeConfigRepository.save(homeConfig);
        log.info("Home layout for language '{}' successfully updated by {}", targetLang, homeConfig.getUpdatedBy());

        request.setLayoutVersion(saved.getLayoutVersion());
        request.setLanguage(saved.getLanguageCode());
        return request;
    }

    @Override
    public UploadImageResponse uploadCmsImage(MultipartFile file, String folder) {
        String cleanFolder = (folder != null && !folder.isBlank()) ? folder.trim() : "cms";
        String publicUrl = fileStorageService.storeImageFile(file, cleanFolder);
        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "image";
        return new UploadImageResponse(publicUrl, fileName, file.getSize(), file.getContentType());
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

    /**
     * Inspects inaugural_cohort_countdown module.
     * Excludes module if auto_hide_when_expired is true and target_datetime is before now.
     */
    private boolean isModuleExpired(HomePageModuleDto module, Instant now) {
        if (module == null || !"inaugural_cohort_countdown".equalsIgnoreCase(module.getType())) {
            return false;
        }
        Map<String, Object> content = module.getContent();
        if (content == null) {
            return false;
        }

        Object autoHideObj = content.get("auto_hide_when_expired");
        boolean autoHide = false;
        if (autoHideObj instanceof Boolean b) {
            autoHide = b;
        } else if (autoHideObj instanceof String s) {
            autoHide = Boolean.parseBoolean(s.trim());
        }

        if (!autoHide) {
            return false;
        }

        Object targetObj = content.get("target_datetime");
        if (targetObj == null) {
            return false;
        }

        try {
            Instant targetInstant;
            if (targetObj instanceof Instant inst) {
                targetInstant = inst;
            } else {
                targetInstant = Instant.parse(targetObj.toString().trim());
            }
            return targetInstant.isBefore(now);
        } catch (Exception e) {
            log.warn("Could not parse target_datetime '{}' for inaugural_cohort_countdown: {}", targetObj, e.getMessage());
            return false;
        }
    }
}

