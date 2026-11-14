package com.vis.incubator.modules.cms.repository;

import com.vis.incubator.modules.cms.model.FooterConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FooterConfigRepository extends JpaRepository<FooterConfig, Long> {

    Optional<FooterConfig> findByLanguageCodeAndActiveTrue(String languageCode);

    Optional<FooterConfig> findByLanguageCode(String languageCode);

    boolean existsByLanguageCode(String languageCode);
}

