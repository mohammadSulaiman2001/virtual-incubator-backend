package com.vis.incubator.modules.cms.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.modules.cms.dto.CreateRoleFormFieldRequest;
import com.vis.incubator.modules.cms.dto.RoleFormFieldConfigResponse;
import com.vis.incubator.modules.cms.dto.UpdateRoleFormFieldRequest;
import com.vis.incubator.modules.cms.service.CmsFormService;
import com.vis.incubator.modules.user.model.Role;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cms/forms")
public class CmsFormController {

    private final CmsFormService cmsFormService;

    public CmsFormController(CmsFormService cmsFormService) {
        this.cmsFormService = cmsFormService;
    }

    /**
     * Public endpoint: fetches active dynamic form fields for the specified role.
     */
    @GetMapping("/{role}")
    public ResponseEntity<ApiResponse<List<RoleFormFieldConfigResponse>>> getPublicFormFields(
            @PathVariable("role") Role role) {
        List<RoleFormFieldConfigResponse> fields = cmsFormService.getPublicFormFields(role);
        return ResponseEntity.ok(ApiResponse.success("Dynamic form fields retrieved successfully", fields));
    }

    /**
     * Admin endpoint: fetches all form fields (including inactive) for a role.
     */
    @GetMapping("/{role}/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<RoleFormFieldConfigResponse>>> getAllFormFields(
            @PathVariable("role") Role role) {
        List<RoleFormFieldConfigResponse> fields = cmsFormService.getAllFormFields(role);
        return ResponseEntity.ok(ApiResponse.success("All form fields retrieved successfully", fields));
    }

    /**
     * Admin endpoint: creates a new dynamic form field.
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RoleFormFieldConfigResponse>> createFormField(
            @Valid @RequestBody CreateRoleFormFieldRequest request) {
        RoleFormFieldConfigResponse created = cmsFormService.createFormField(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Dynamic form field created successfully", created));
    }

    /**
     * Admin endpoint: updates an existing dynamic form field.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RoleFormFieldConfigResponse>> updateFormField(
            @PathVariable("id") Long id,
            @RequestBody UpdateRoleFormFieldRequest request) {
        RoleFormFieldConfigResponse updated = cmsFormService.updateFormField(id, request);
        return ResponseEntity.ok(ApiResponse.success("Dynamic form field updated successfully", updated));
    }

    /**
     * Admin endpoint: toggles active status of a form field.
     */
    @PatchMapping("/{id}/toggle")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RoleFormFieldConfigResponse>> toggleFieldActive(
            @PathVariable("id") Long id) {
        RoleFormFieldConfigResponse updated = cmsFormService.toggleFieldActive(id);
        return ResponseEntity.ok(ApiResponse.success("Dynamic form field active status toggled", updated));
    }

    /**
     * Admin endpoint: deletes a form field.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteFormField(@PathVariable("id") Long id) {
        cmsFormService.deleteFormField(id);
        return ResponseEntity.ok(ApiResponse.success("Dynamic form field deleted successfully"));
    }
}
