package com.vis.incubator.modules.user.service;

import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.modules.cms.model.UserSubmittedField;
import com.vis.incubator.modules.cms.repository.UserSubmittedFieldRepository;
import com.vis.incubator.modules.cms.service.CmsFormService;
import com.vis.incubator.modules.storage.service.FileStorageService;
import com.vis.incubator.modules.user.dto.UpdateProfileRequest;
import com.vis.incubator.modules.user.dto.UserProfileResponse;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final UserSubmittedFieldRepository userSubmittedFieldRepository;
    private final CmsFormService cmsFormService;
    private final FileStorageService fileStorageService;

    public UserServiceImpl(UserRepository userRepository,
                           UserSubmittedFieldRepository userSubmittedFieldRepository,
                           CmsFormService cmsFormService,
                           FileStorageService fileStorageService) {
        this.userRepository = userRepository;
        this.userSubmittedFieldRepository = userSubmittedFieldRepository;
        this.cmsFormService = cmsFormService;
        this.fileStorageService = fileStorageService;
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        List<UserSubmittedField> fields = userSubmittedFieldRepository.findByUserId(user.getId());
        Map<String, String> fieldMap = new HashMap<>();
        for (UserSubmittedField f : fields) {
            fieldMap.put(f.getFieldKey(), f.getFieldValue());
        }

        Long ventureId = user.getEmployerVenture() != null ? user.getEmployerVenture().getId() : null;
        String ventureName = user.getEmployerVenture() != null
                ? user.getEmployerVenture().getFirstName() + " " + user.getEmployerVenture().getLastName()
                : null;

        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhoneNumber(),
                user.getProfilePictureUrl(),
                user.getRole(),
                user.getStatus(),
                user.isEmailVerified(),
                user.getCreatedAt(),
                fieldMap,
                ventureId,
                ventureName,
                user.getJobTitle()
        );
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        if (request != null) {
            if (request.firstName() != null && !request.firstName().isBlank()) {
                user.setFirstName(request.firstName().trim());
            }
            if (request.lastName() != null && !request.lastName().isBlank()) {
                user.setLastName(request.lastName().trim());
            }
            if (request.phoneNumber() != null) {
                user.setPhoneNumber(request.phoneNumber().trim());
            }
            if (request.profilePictureUrl() != null && !request.profilePictureUrl().isBlank()) {
                user.setProfilePictureUrl(request.profilePictureUrl().trim());
            }

            userRepository.save(user);

            if (request.dynamicFields() != null && !request.dynamicFields().isEmpty()) {
                cmsFormService.upsertSubmittedFields(user, request.dynamicFields(), false);
            }
        }

        log.info("Profile updated for user: {}", user.getEmail());
        return getProfile(user.getEmail());
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfileWithFiles(
            String email,
            UpdateProfileRequest metadata,
            MultipartFile profilePhoto,
            MultipartFile pitchDeck,
            MultipartFile document) {

        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        Map<String, String> dynamicFields = new HashMap<>();
        if (metadata != null && metadata.dynamicFields() != null) {
            dynamicFields.putAll(metadata.dynamicFields());
        }

        String photoUrl = (metadata != null) ? metadata.profilePictureUrl() : null;

        if (profilePhoto != null && !profilePhoto.isEmpty()) {
            photoUrl = fileStorageService.storeFile(profilePhoto, "photos", user.getId());
            user.setProfilePictureUrl(photoUrl);
            userRepository.save(user);
        }

        if (pitchDeck != null && !pitchDeck.isEmpty()) {
            String pitchDeckUrl = fileStorageService.storeFile(pitchDeck, "documents", user.getId());
            dynamicFields.put("pitchDeckUrl", pitchDeckUrl);
        }

        if (document != null && !document.isEmpty()) {
            String docUrl = fileStorageService.storeFile(document, "documents", user.getId());
            dynamicFields.put("verificationDocumentUrl", docUrl);
        }

        UpdateProfileRequest updatedRequest = new UpdateProfileRequest(
                metadata != null ? metadata.firstName() : null,
                metadata != null ? metadata.lastName() : null,
                metadata != null ? metadata.phoneNumber() : null,
                photoUrl,
                dynamicFields
        );

        return updateProfile(email, updatedRequest);
    }

    @Override
    @Transactional
    public String uploadUserFile(String email, MultipartFile file, String subDirectory, String fieldKey) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        String cleanSubDir = (subDirectory != null && !subDirectory.isBlank()) ? subDirectory : "uploads";
        String fileUrl = fileStorageService.storeFile(file, cleanSubDir, user.getId());

        if (fieldKey != null && !fieldKey.isBlank()) {
            if (fieldKey.equalsIgnoreCase("profilePicture") || fieldKey.equalsIgnoreCase("profilePictureUrl")) {
                user.setProfilePictureUrl(fileUrl);
                userRepository.save(user);
            } else {
                cmsFormService.upsertSubmittedFields(user, Map.of(fieldKey, fileUrl), false);
            }
        }

        log.info("Uploaded user file for {} in dir {}: {}", user.getEmail(), cleanSubDir, fileUrl);
        return fileUrl;
    }
}
