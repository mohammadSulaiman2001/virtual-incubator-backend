package com.vis.incubator.modules.cms.repository;

import com.vis.incubator.modules.cms.model.HomeConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HomeConfigRepository extends JpaRepository<HomeConfig, Long> {

    Optional<HomeConfig> findByLanguageCode(String languageCode);

    Optional<HomeConfig> findByLanguageCodeAndActiveTrue(String languageCode);

    boolean existsByLanguageCode(String languageCode);
}

