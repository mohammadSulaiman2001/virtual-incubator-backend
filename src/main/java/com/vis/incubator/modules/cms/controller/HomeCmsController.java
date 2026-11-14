package com.vis.incubator.modules.cms.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.modules.cms.dto.HomePageLayoutDto;
import com.vis.incubator.modules.cms.dto.UploadImageResponse;
import com.vis.incubator.modules.cms.service.HomeCmsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping({"/api/cms", "/api/v1/cms"})
public class HomeCmsController {

    private final HomeCmsService homeCmsService;

    public HomeCmsController(HomeCmsService homeCmsService) {
        this.homeCmsService = homeCmsService;
    }

    /**
     * Public endpoint: retrieves the home page layout structure.
     * Content language is driven by the incoming Accept-Language header or explicit `lang` query param.
     *
     * GET /api/cms/home
     * GET /api/v1/cms/home
     */
    @GetMapping("/home")
    public ResponseEntity<ApiResponse<HomePageLayoutDto>> getHomeLayout(
            @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage,
            @RequestParam(value = "lang", required = false) String lang) {
        HomePageLayoutDto layout = homeCmsService.getHomeLayout(acceptLanguage, lang);
        return ResponseEntity.ok(ApiResponse.success("Home page layout retrieved successfully", layout));
    }

    /**
     * Admin/Manager secured endpoint: updates the home page layout structure.
     * Validates layout structure, module order, and lazy loading strategies.
     *
     * PUT /api/cms/home
     * PUT /api/v1/cms/home
     */
    @PutMapping("/home")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<HomePageLayoutDto>> updateHomeLayout(
            @RequestHeader(value = HttpHeaders.ACCEPT_LANGUAGE, required = false) String acceptLanguage,
            @RequestParam(value = "lang", required = false) String lang,
            @Valid @RequestBody HomePageLayoutDto request,
            @AuthenticationPrincipal UserDetails userDetails) {
        String updatedBy = userDetails != null ? userDetails.getUsername() : "ADMIN";
        HomePageLayoutDto updated = homeCmsService.updateHomeLayout(acceptLanguage, lang, request, updatedBy);
        return ResponseEntity.ok(ApiResponse.success("Home page layout updated successfully", updated));
    }

    /**
     * Admin/Manager secured endpoint: uploads an image for the home page CMS.
     * Strictly validates max size 2MB and allowed formats: JPG, PNG, WebP, SVG.
     * Files are stored under the local `./uploads` directory and served via `/uploads/**`.
     *
     * POST /api/cms/upload
     * POST /api/v1/cms/upload
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<UploadImageResponse>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", required = false, defaultValue = "cms") String folder) {
        UploadImageResponse response = homeCmsService.uploadCmsImage(file, folder);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Image uploaded successfully", response));
    }
}

