package com.vis.incubator.modules.cms.repository;

import com.vis.incubator.modules.cms.model.CmsPage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CmsPageRepository extends JpaRepository<CmsPage, Long> {

    Optional<CmsPage> findBySlugAndLanguageCodeAndIsPublishedTrue(String slug, String languageCode);

    Optional<CmsPage> findBySlugAndLanguageCode(String slug, String languageCode);

    boolean existsBySlugAndLanguageCode(String slug, String languageCode);

    List<CmsPage> findBySlug(String slug);
}

