package com.vis.incubator.modules.cms.service;

import com.vis.incubator.modules.cms.dto.HomePageLayoutDto;
import com.vis.incubator.modules.cms.dto.UploadImageResponse;
import org.springframework.web.multipart.MultipartFile;

public interface HomeCmsService {

    /**
     * Retrieves the home page layout structure according to language preference.
     *
     * @param acceptLanguage incoming Accept-Language header (e.g., "ar", "en-US")
     * @param queryLang      optional explicit language parameter (e.g., "ar", "en")
     * @return bilingual layout DTO with eager/lazy loading strategy metadata
     */
    HomePageLayoutDto getHomeLayout(String acceptLanguage, String queryLang);

    /**
     * Updates or creates the home page layout structure for a specific language.
     *
     * @param acceptLanguage incoming Accept-Language header
     * @param queryLang      optional language query parameter
     * @param request        the new layout payload
     * @param updatedBy      username or email of administrator/manager making update
     * @return persisted layout DTO
     */
    HomePageLayoutDto updateHomeLayout(String acceptLanguage, String queryLang, HomePageLayoutDto request, String updatedBy);

    /**
     * Uploads and strictly validates an image file (max 2MB, JPG/PNG/WebP/SVG).
     *
     * @param file   uploaded image
     * @param folder target folder name (e.g. "cms", "banners")
     * @return response containing accessible public URL
     */
    UploadImageResponse uploadCmsImage(MultipartFile file, String folder);
}

