package com.assignment.luckydip.service;

import com.assignment.luckydip.config.CacheConfig;
import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.enums.WinnerStatus;
import com.assignment.luckydip.repository.LuckyDipRepository;
import com.assignment.luckydip.repository.WinnerHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EligibilityService {

    private static final List<WinnerStatus> SELECTION_STATUSES = List.of(
            WinnerStatus.PENDING_PAYMENT,
            WinnerStatus.CONFIRMED,
            WinnerStatus.FAILED,
            WinnerStatus.EXPIRED);

    private final LuckyDipRepository luckyDipRepository;
    private final LuckyDipLookupService luckyDipLookupService;
    private final WinnerHistoryRepository winnerHistoryRepository;

    @Cacheable(value = CacheConfig.REGISTRATION_INELIGIBLE_USER_IDS, key = "#currentLuckyDipId")
    public Set<Long> getRegistrationIneligibleUserIds(Long currentLuckyDipId) {
        return getSelectedUserIdsFromLastFivePreviousLuckyDips(currentLuckyDipId);
    }

    @Cacheable(value = CacheConfig.WINNER_SELECTION_EXCLUDED_USER_IDS, key = "#currentLuckyDipId")
    public Set<Long> getWinnerSelectionExcludedUserIds(Long currentLuckyDipId) {
        Set<Long> excludedUserIds = new HashSet<>(getRegistrationIneligibleUserIds(currentLuckyDipId));
        excludedUserIds.addAll(winnerHistoryRepository.findUserIdsByLuckyDipId(currentLuckyDipId));
        return excludedUserIds;
    }

    private Set<Long> getSelectedUserIdsFromLastFivePreviousLuckyDips(Long currentLuckyDipId) {
        LuckyDip currentLuckyDip = luckyDipLookupService.getLuckyDipOrThrow(currentLuckyDipId);

        List<LuckyDip> lastFivePrevious = luckyDipRepository.findLastFiveBeforeStartTime(
                currentLuckyDip.getStartTime(),
                PageRequest.of(0, 5));

        if (lastFivePrevious.isEmpty()) {
            return Collections.emptySet();
        }

        List<Long> luckyDipIds = lastFivePrevious.stream()
                .map(LuckyDip::getId)
                .toList();

        return winnerHistoryRepository.findByLuckyDipIdInAndStatusIn(luckyDipIds, SELECTION_STATUSES)
                .stream()
                .map(wh -> wh.getUser().getId())
                .collect(Collectors.toSet());
    }
}
