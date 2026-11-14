package com.vis.incubator.modules.cms.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.cms.dto.FooterConfigDto;
import com.vis.incubator.modules.cms.service.FooterCmsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping({"/api/cms/footer", "/api/v1/cms/footer"})
public class FooterCmsController {

    private final FooterCmsService footerCmsService;
    private final MessageService messageService;

    public FooterCmsController(FooterCmsService footerCmsService, MessageService messageService) {
        this.footerCmsService = footerCmsService;
        this.messageService = messageService;
    }

    /**
     * Public endpoint: retrieves global footer configuration.
     * Content language is driven by the incoming Accept-Language header or explicit `lang` query param.
     * Cached client-side and server-side.
     *
     * GET /api/cms/footer
     * GET /api/v1/cms/footer
     */
    @GetMapping
    public ResponseEntity<ApiResponse<FooterConfigDto>> getFooter(
            @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage,
            @RequestParam(value = "lang", required = false) String lang,
            HttpServletRequest request) {
        FooterConfigDto footer = footerCmsService.getFooter(acceptLanguage, lang);
        String message = messageService.getMessage("cms.footer.retrieved", request.getLocale());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                .body(ApiResponse.success(message, footer));
    }

    /**
     * Staff secured endpoint (ADMIN or MANAGER only): updates global footer configuration.
     *
     * PUT /api/cms/footer
     * PUT /api/v1/cms/footer
     */
    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<FooterConfigDto>> updateFooter(
            @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage,
            @RequestParam(value = "lang", required = false) String lang,
            @Valid @RequestBody FooterConfigDto requestBody,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {
        String updatedBy = userDetails != null ? userDetails.getUsername() : "ADMIN";
        FooterConfigDto updated = footerCmsService.updateFooter(acceptLanguage, lang, requestBody, updatedBy);
        String message = messageService.getMessage("cms.footer.updated", request.getLocale());

        return ResponseEntity.ok(ApiResponse.success(message, updated));
    }
}

