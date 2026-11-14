package com.vis.incubator.modules.cms.repository;

import com.vis.incubator.modules.cms.model.EmailTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmailTemplateRepository extends JpaRepository<EmailTemplate, Long> {

    Optional<EmailTemplate> findByTemplateKeyAndLanguageCode(String templateKey, String languageCode);

    boolean existsByTemplateKeyAndLanguageCode(String templateKey, String languageCode);

    List<EmailTemplate> findByTemplateKey(String templateKey);
}
