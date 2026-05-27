package com.assignment.luckydip.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String REGISTRATION_INELIGIBLE_USER_IDS = "registrationIneligibleUserIds";
    public static final String WINNER_SELECTION_EXCLUDED_USER_IDS = "winnerSelectionExcludedUserIds";

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager(
                REGISTRATION_INELIGIBLE_USER_IDS,
                WINNER_SELECTION_EXCLUDED_USER_IDS);
    }
}
