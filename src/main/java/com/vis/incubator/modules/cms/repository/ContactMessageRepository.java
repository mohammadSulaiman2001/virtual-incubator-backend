package com.vis.incubator.modules.cms.repository;

import com.vis.incubator.modules.cms.model.ContactMessage;
import com.vis.incubator.modules.cms.model.ContactMessageStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

    Page<ContactMessage> findByStatus(ContactMessageStatus status, Pageable pageable);
}

