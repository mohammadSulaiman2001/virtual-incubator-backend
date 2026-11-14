package com.vis.incubator.modules.user.service;

import com.vis.incubator.modules.user.dto.UpdateProfileRequest;
import com.vis.incubator.modules.user.dto.UserProfileResponse;
import org.springframework.web.multipart.MultipartFile;

public interface UserService {

    /**
     * Retrieves the profile of the user identified by email, including all submitted dynamic fields.
     */
    UserProfileResponse getProfile(String email);

    /**
     * Updates standard user attributes and dynamic attributes.
     */
    UserProfileResponse updateProfile(String email, UpdateProfileRequest request);

    /**
     * Updates profile attributes and uploads binary files (photos, PDFs, pitch decks),
     * automatically associating their stored URLs with the user's dynamic config.
     */
    UserProfileResponse updateProfileWithFiles(
            String email,
            UpdateProfileRequest metadata,
            MultipartFile profilePhoto,
            MultipartFile pitchDeck,
            MultipartFile document
    );

    /**
     * Standalone file upload helper returning the relative/cloud URL.
     */
    String uploadUserFile(String email, MultipartFile file, String subDirectory, String fieldKey);
}
