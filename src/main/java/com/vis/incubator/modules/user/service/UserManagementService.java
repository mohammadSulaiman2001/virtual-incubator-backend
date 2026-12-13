package com.vis.incubator.modules.user.service;

import com.vis.incubator.common.exception.AppException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.modules.cms.model.UserSubmittedField;
import com.vis.incubator.modules.user.dto.UserApprovalResponse;
import com.vis.incubator.modules.user.dto.UserProfileResponse;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import com.vis.incubator.modules.user.repository.UserSpecifications;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserManagementService {

    private static final Logger log = LoggerFactory.getLogger(UserManagementService.class);

    private final UserRepository userRepository;
    private final com.vis.incubator.common.service.MessageService messageService;

    public UserManagementService(UserRepository userRepository,
                                 com.vis.incubator.common.service.MessageService messageService) {
        this.userRepository = userRepository;
        this.messageService = messageService;
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> getUsersByStatus(AccountStatus status) {
        List<User> users = (status != null)
                ? userRepository.findByStatus(status)
                : userRepository.findAll();

        return users.stream()
                .map(this::mapToProfileResponse)
                .toList();
    }

    /**
     * Advanced dynamic filtering for Manager Approvals using Spring Data JPA Specifications.
     * Supports filtering by role, status, search keyword (name/email), pagination, and sorting.
     */
    @Transactional(readOnly = true)
    public Page<UserProfileResponse> getApprovals(Role role, String status, String keyword, Pageable pageable) {
        Specification<User> spec = UserSpecifications.withFilter(role, status, keyword);
        Page<User> usersPage = userRepository.findAll(spec, pageable);
        log.info("Manager queried approvals with role={}, status={}, keyword={}, returned {} elements",
                role, status, keyword, usersPage.getTotalElements());
        return usersPage.map(this::mapToProfileResponse);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return mapToProfileResponse(user);
    }

    @Transactional
    public UserApprovalResponse approveUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        if (user.getStatus() != AccountStatus.PENDING_MANAGER_APPROVAL) {
            throw new AppException(
                    messageService.getMessage("manager.approval.invalid_status", user.getStatus()),
                    HttpStatus.BAD_REQUEST
            );
        }

        user.setStatus(AccountStatus.ACTIVE);
        User saved = userRepository.save(user);
        log.info("Manager approved user id: {}, email: {}, new status: ACTIVE", saved.getId(), saved.getEmail());

        return new UserApprovalResponse(
                saved.getId(),
                saved.getEmail(),
                saved.getRole(),
                saved.getStatus(),
                messageService.getMessage("manager.approval.success")
        );
    }

    @Transactional
    public UserApprovalResponse rejectUser(Long id, String reason) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        user.setStatus(AccountStatus.REJECTED);
        User saved = userRepository.save(user);
        log.info("Manager rejected user id: {}, email: {}, reason: {}", saved.getId(), saved.getEmail(), reason);

        String baseMsg = messageService.getMessage("manager.rejection.success");
        return new UserApprovalResponse(
                saved.getId(),
                saved.getEmail(),
                saved.getRole(),
                saved.getStatus(),
                baseMsg + (reason != null && !reason.isBlank() ? ": " + reason : "")
        );
    }

    @Transactional
    public UserApprovalResponse deactivateUser(Long id, String reason) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        user.setStatus(AccountStatus.DEACTIVATED);
        User saved = userRepository.save(user);
        log.info("Manager deactivated user id: {}, email: {}, reason: {}", saved.getId(), saved.getEmail(), reason);

        String baseMsg = messageService.getMessage("manager.deactivation.success");
        return new UserApprovalResponse(
                saved.getId(),
                saved.getEmail(),
                saved.getRole(),
                saved.getStatus(),
                baseMsg + (reason != null && !reason.isBlank() ? ": " + reason : "")
        );
    }

    @Transactional
    public UserApprovalResponse reactivateUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        user.setStatus(AccountStatus.ACTIVE);
        User saved = userRepository.save(user);
        log.info("Manager reactivated user id: {}, email: {}", saved.getId(), saved.getEmail());

        return new UserApprovalResponse(
                saved.getId(),
                saved.getEmail(),
                saved.getRole(),
                saved.getStatus(),
                messageService.getMessage("manager.reactivation.success")
        );
    }

    private UserProfileResponse mapToProfileResponse(User user) {
        Map<String, String> fieldMap = new HashMap<>();
        if (user.getSubmittedFields() != null) {
            for (UserSubmittedField sf : user.getSubmittedFields()) {
                fieldMap.put(sf.getFieldKey(), sf.getFieldValue());
            }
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
}
