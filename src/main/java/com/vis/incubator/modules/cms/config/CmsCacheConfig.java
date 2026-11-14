package com.vis.incubator.modules.cms.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cache configuration for CMS dynamic contents (e.g. Footer configs, static page layouts).
 */
@Configuration
@EnableCaching
public class CmsCacheConfig {

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("footerConfig", "cmsPages");
    }
}

