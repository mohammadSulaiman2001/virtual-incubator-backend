package com.vis.incubator.modules.cms.service;

import com.vis.incubator.modules.cms.dto.ContactMessageResponse;
import com.vis.incubator.modules.cms.dto.CreateContactMessageRequest;
import com.vis.incubator.modules.cms.dto.UpdateContactMessageStatusRequest;
import com.vis.incubator.modules.cms.model.ContactMessageStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ContactMessageService {

    ContactMessageResponse submitInquiry(CreateContactMessageRequest request);

    Page<ContactMessageResponse> getInquiries(ContactMessageStatus status, Pageable pageable);

    ContactMessageResponse updateInquiryStatus(Long id, UpdateContactMessageStatusRequest request, String staffEmail);
}

