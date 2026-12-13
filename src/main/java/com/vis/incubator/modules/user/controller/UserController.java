package com.vis.incubator.modules.user.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.user.dto.UpdateProfileRequest;
import com.vis.incubator.modules.user.dto.UserProfileResponse;
import com.vis.incubator.modules.user.service.UserService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping({"/api/v1/user", "/api/user"})
public class UserController {

    private final UserService userService;
    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    public UserController(UserService userService, MessageService messageService, ObjectMapper objectMapper) {
        this.userService = userService;
        this.messageService = messageService;
        this.objectMapper = objectMapper;
    }

    /**
     * GET /api/user/profile (and /api/v1/user/profile)
     * Retrieves the profile of the currently authenticated user including dynamic attributes.
     */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile(@AuthenticationPrincipal UserDetails userDetails) {
        UserProfileResponse response = userService.getProfile(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(
                messageService.getMessage("user.profile.fetch_success"),
                response
        ));
    }

    /**
     * PUT /api/user/profile (and /api/v1/user/profile)
     * Updates standard user details and dynamic fields via JSON payload.
     */
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody UpdateProfileRequest request) {
        UserProfileResponse response = userService.updateProfile(userDetails.getUsername(), request);
        return ResponseEntity.ok(ApiResponse.success(
                messageService.getMessage("user.profile.update_success"),
                response
        ));
    }

    /**
     * PUT /api/user/config (and /api/v1/user/config, /api/user/profile/multipart)
     * Handles dynamic configuration updates containing binary files (e.g. photos, pitch decks, PDFs) alongside JSON metadata.
     */
    @PutMapping(value = {"/config", "/profile/multipart"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfileMultipart(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestPart(value = "metadata", required = false) String metadataJson,
            @RequestPart(value = "profilePhoto", required = false) MultipartFile profilePhoto,
            @RequestPart(value = "pitchDeck", required = false) MultipartFile pitchDeck,
            @RequestPart(value = "document", required = false) MultipartFile document) throws JsonProcessingException {

        UpdateProfileRequest metadata = null;
        if (metadataJson != null && !metadataJson.isBlank()) {
            metadata = objectMapper.readValue(metadataJson, UpdateProfileRequest.class);
        }

        UserProfileResponse response = userService.updateProfileWithFiles(
                userDetails.getUsername(),
                metadata,
                profilePhoto,
                pitchDeck,
                document
        );

        return ResponseEntity.ok(ApiResponse.success(
                messageService.getMessage("user.config.update_success"),
                response
        ));
    }

    /**
     * POST /api/user/files/upload (and /api/v1/user/files/upload)
     * Standalone file upload helper returning the relative file URL and linking to user config.
     */
    @PostMapping(value = "/files/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadFile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "subDirectory", defaultValue = "uploads") String subDirectory,
            @RequestParam(value = "fieldKey", required = false) String fieldKey) {

        String fileUrl = userService.uploadUserFile(userDetails.getUsername(), file, subDirectory, fieldKey);
        Map<String, String> data = Map.of(
                "fileUrl", fileUrl,
                "subDirectory", subDirectory,
                "fieldKey", fieldKey != null ? fieldKey : ""
        );

        return ResponseEntity.ok(ApiResponse.success(
                messageService.getMessage("user.file.upload_success"),
                data
        ));
    }
}
