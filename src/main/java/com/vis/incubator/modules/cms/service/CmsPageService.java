package com.vis.incubator.modules.cms.service;

import com.vis.incubator.modules.cms.dto.CmsPageResponse;
import com.vis.incubator.modules.cms.dto.UpdateCmsPageRequest;

public interface CmsPageService {

    CmsPageResponse getPage(String slug, String acceptLanguage, String queryLang);

    CmsPageResponse updatePage(String slug, String acceptLanguage, String queryLang, UpdateCmsPageRequest request, String updatedBy);
}

