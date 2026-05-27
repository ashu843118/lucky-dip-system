package com.assignment.luckydip.service;

import com.assignment.luckydip.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

@Service
public class EligibilityCacheEvictionService {

    @CacheEvict(
            value = {
                    CacheConfig.REGISTRATION_INELIGIBLE_USER_IDS,
                    CacheConfig.WINNER_SELECTION_EXCLUDED_USER_IDS
            },
            allEntries = true)
    public void evictSelectionCaches() {
        // Evicts eligibility caches when WinnerHistory changes.
    }
}
