package com.vis.incubator.modules.cms.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.cms.dto.CmsPageResponse;
import com.vis.incubator.modules.cms.dto.UpdateCmsPageRequest;
import com.vis.incubator.modules.cms.service.CmsPageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/cms/pages", "/api/v1/cms/pages"})
public class CmsPageController {

    private final CmsPageService cmsPageService;
    private final MessageService messageService;

    public CmsPageController(CmsPageService cmsPageService, MessageService messageService) {
        this.cmsPageService = cmsPageService;
        this.messageService = messageService;
    }

    /**
     * Public endpoint: retrieves static support page content by slug (e.g. faq, privacy-policy, terms-of-service).
     * Content language is driven by the incoming Accept-Language header or explicit `lang` query param.
     *
     * GET /api/cms/pages/{slug}
     * GET /api/v1/cms/pages/{slug}
     */
    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<CmsPageResponse>> getPage(
            @PathVariable("slug") String slug,
            @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage,
            @RequestParam(value = "lang", required = false) String lang,
            HttpServletRequest request) {
        CmsPageResponse page = cmsPageService.getPage(slug, acceptLanguage, lang);
        String message = messageService.getMessage("cms.page.retrieved", request.getLocale());

        return ResponseEntity.ok(ApiResponse.success(message, page));
    }

    /**
     * Staff secured endpoint (ADMIN or MANAGER only): updates static support page content.
     *
     * PUT /api/cms/pages/{slug}
     * PUT /api/v1/cms/pages/{slug}
     */
    @PutMapping("/{slug}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<CmsPageResponse>> updatePage(
            @PathVariable("slug") String slug,
            @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage,
            @RequestParam(value = "lang", required = false) String lang,
            @Valid @RequestBody UpdateCmsPageRequest requestBody,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {
        String updatedBy = userDetails != null ? userDetails.getUsername() : "ADMIN";
        CmsPageResponse updated = cmsPageService.updatePage(slug, acceptLanguage, lang, requestBody, updatedBy);
        String message = messageService.getMessage("cms.page.updated", request.getLocale());

        return ResponseEntity.ok(ApiResponse.success(message, updated));
    }
}

