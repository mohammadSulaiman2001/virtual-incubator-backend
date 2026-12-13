package com.vis.incubator.modules.cms.service;

import com.vis.incubator.common.exception.AppException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.modules.cms.dto.ContactMessageResponse;
import com.vis.incubator.modules.cms.dto.CreateContactMessageRequest;
import com.vis.incubator.modules.cms.dto.UpdateContactMessageStatusRequest;
import com.vis.incubator.modules.cms.model.ContactMessage;
import com.vis.incubator.modules.cms.model.ContactMessageStatus;
import com.vis.incubator.modules.cms.repository.ContactMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContactMessageServiceImpl implements ContactMessageService {

    private static final Logger log = LoggerFactory.getLogger(ContactMessageServiceImpl.class);

    private final ContactMessageRepository contactMessageRepository;

    public ContactMessageServiceImpl(ContactMessageRepository contactMessageRepository) {
        this.contactMessageRepository = contactMessageRepository;
    }

    @Override
    @Transactional
    public ContactMessageResponse submitInquiry(CreateContactMessageRequest request) {
        if (request == null) {
            throw new AppException("Inquiry request cannot be null", HttpStatus.BAD_REQUEST);
        }

        ContactMessage entity = new ContactMessage(
                request.getFullName().trim(),
                request.getEmail().trim().toLowerCase(),
                request.getPhoneNumber() != null ? request.getPhoneNumber().trim() : null,
                request.getSubject().trim(),
                request.getMessage().trim()
        );
        entity.setStatus(ContactMessageStatus.NEW);

        ContactMessage saved = contactMessageRepository.save(entity);
        log.info("New visitor Contact Us inquiry submitted [id={}, email='{}', subject='{}']",
                saved.getId(), saved.getEmail(), saved.getSubject());

        return ContactMessageResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ContactMessageResponse> getInquiries(ContactMessageStatus status, Pageable pageable) {
        Page<ContactMessage> page;
        if (status != null) {
            page = contactMessageRepository.findByStatus(status, pageable);
        } else {
            page = contactMessageRepository.findAll(pageable);
        }
        return page.map(ContactMessageResponse::fromEntity);
    }

    @Override
    @Transactional
    public ContactMessageResponse updateInquiryStatus(Long id, UpdateContactMessageStatusRequest request, String staffEmail) {
        if (id == null) {
            throw new AppException("Inquiry ID cannot be null", HttpStatus.BAD_REQUEST);
        }
        if (request == null || request.getStatus() == null) {
            throw new AppException("Status is required", HttpStatus.BAD_REQUEST);
        }

        ContactMessage message = contactMessageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contact message not found with ID: " + id));

        message.setStatus(request.getStatus());
        if (request.getAdminNotes() != null) {
            message.setAdminNotes(request.getAdminNotes().trim());
        }
        message.setHandledBy(staffEmail != null ? staffEmail : "STAFF");

        ContactMessage updated = contactMessageRepository.save(message);
        log.info("Contact message [id={}] updated to status '{}' by staff '{}'", id, updated.getStatus(), staffEmail);

        return ContactMessageResponse.fromEntity(updated);
    }
}

