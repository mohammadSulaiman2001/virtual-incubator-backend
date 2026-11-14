package com.vis.incubator.modules.cms.controller;

import com.vis.incubator.common.response.ApiResponse;
import com.vis.incubator.common.service.MessageService;
import com.vis.incubator.modules.cms.dto.ContactMessageResponse;
import com.vis.incubator.modules.cms.dto.CreateContactMessageRequest;
import com.vis.incubator.modules.cms.dto.UpdateContactMessageStatusRequest;
import com.vis.incubator.modules.cms.model.ContactMessageStatus;
import com.vis.incubator.modules.cms.service.ContactMessageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/cms/contact-messages", "/api/v1/cms/contact-messages"})
public class ContactMessageController {

    private final ContactMessageService contactMessageService;
    private final MessageService messageService;

    public ContactMessageController(ContactMessageService contactMessageService, MessageService messageService) {
        this.contactMessageService = contactMessageService;
        this.messageService = messageService;
    }

    /**
     * Public endpoint: visitors submit Contact Us inquiries.
     * Returns a localized confirmation message (en/ar) based on Accept-Language header.
     *
     * POST /api/cms/contact-messages
     * POST /api/v1/cms/contact-messages
     */
    @PostMapping
    public ResponseEntity<ApiResponse<ContactMessageResponse>> submitInquiry(
            @Valid @RequestBody CreateContactMessageRequest request,
            HttpServletRequest servletRequest) {
        ContactMessageResponse response = contactMessageService.submitInquiry(request);
        String message = messageService.getMessage("cms.contact.submitted", servletRequest.getLocale());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(message, response));
    }

    /**
     * Staff secured endpoint (ADMIN or MANAGER only): paginated list of inquiries with optional status filter.
     *
     * GET /api/cms/contact-messages?status=NEW&page=0&size=20
     * GET /api/v1/cms/contact-messages?status=NEW&page=0&size=20
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<Page<ContactMessageResponse>>> getInquiries(
            @RequestParam(value = "status", required = false) ContactMessageStatus status,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "sort", defaultValue = "createdAt,desc") String sort,
            HttpServletRequest servletRequest) {

        Sort sortObj = Sort.by(Sort.Direction.DESC, "createdAt");
        if (sort != null && sort.contains(",")) {
            String[] parts = sort.split(",");
            Sort.Direction direction = parts.length > 1 && parts[1].equalsIgnoreCase("asc") ? Sort.Direction.ASC : Sort.Direction.DESC;
            sortObj = Sort.by(direction, parts[0]);
        }

        Pageable pageable = PageRequest.of(page, size, sortObj);
        Page<ContactMessageResponse> result = contactMessageService.getInquiries(status, pageable);
        String message = messageService.getMessage("cms.contact.retrieved", servletRequest.getLocale());

        return ResponseEntity.ok(ApiResponse.success(message, result));
    }

    /**
     * Staff secured endpoint (ADMIN or MANAGER only): updates inquiry status and admin notes.
     * Records staff email in handled_by.
     *
     * PATCH /api/cms/contact-messages/{id}/status
     * PATCH /api/v1/cms/contact-messages/{id}/status
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<ContactMessageResponse>> updateInquiryStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateContactMessageStatusRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest servletRequest) {
        String staffEmail = userDetails != null ? userDetails.getUsername() : "STAFF";
        ContactMessageResponse response = contactMessageService.updateInquiryStatus(id, request, staffEmail);
        String message = messageService.getMessage("cms.contact.updated", servletRequest.getLocale());

        return ResponseEntity.ok(ApiResponse.success(message, response));
    }
}

