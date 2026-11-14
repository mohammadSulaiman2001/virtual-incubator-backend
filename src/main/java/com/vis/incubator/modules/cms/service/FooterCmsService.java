package com.vis.incubator.modules.cms.service;

import com.vis.incubator.modules.cms.dto.FooterConfigDto;

public interface FooterCmsService {

    FooterConfigDto getFooter(String acceptLanguage, String queryLang);

    FooterConfigDto updateFooter(String acceptLanguage, String queryLang, FooterConfigDto request, String updatedBy);
}

