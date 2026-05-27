package com.assignment.luckydip.service;

import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.entity.UserIdentity;
import com.assignment.luckydip.entity.WinnerHistory;
import com.assignment.luckydip.enums.WinnerStatus;
import com.assignment.luckydip.repository.LuckyDipRepository;
import com.assignment.luckydip.repository.WinnerHistoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EligibilityServiceTest {

    @Mock
    private LuckyDipRepository luckyDipRepository;
    @Mock
    private LuckyDipLookupService luckyDipLookupService;
    @Mock
    private WinnerHistoryRepository winnerHistoryRepository;

    @InjectMocks
    private EligibilityService eligibilityService;

    @Test
    void getRegistrationIneligibleUserIdsIncludesAllSelectionStatuses() {
        LuckyDip current = LuckyDip.builder()
                .id(10L)
                .startTime(LocalDateTime.now())
                .build();
        LuckyDip previous = LuckyDip.builder()
                .id(1L)
                .startTime(LocalDateTime.now().minusDays(1))
                .build();
        UserIdentity user = UserIdentity.builder().id(5L).build();
        WinnerHistory failedSelection = WinnerHistory.builder()
                .user(user)
                .status(WinnerStatus.FAILED)
                .build();

        when(luckyDipLookupService.getLuckyDipOrThrow(10L)).thenReturn(current);
        when(luckyDipRepository.findLastFiveBeforeStartTime(eq(current.getStartTime()), any(Pageable.class)))
                .thenReturn(List.of(previous));
        when(winnerHistoryRepository.findByLuckyDipIdInAndStatusIn(eq(List.of(1L)), any()))
                .thenReturn(List.of(failedSelection));

        Set<Long> result = eligibilityService.getRegistrationIneligibleUserIds(10L);

        assertEquals(Set.of(5L), result);
    }

    @Test
    void getWinnerSelectionExcludedUserIdsIncludesCurrentLuckyDipSelections() {
        LuckyDip current = LuckyDip.builder()
                .id(10L)
                .startTime(LocalDateTime.now())
                .build();

        when(luckyDipLookupService.getLuckyDipOrThrow(10L)).thenReturn(current);
        when(luckyDipRepository.findLastFiveBeforeStartTime(eq(current.getStartTime()), any(Pageable.class)))
                .thenReturn(List.of());
        when(winnerHistoryRepository.findUserIdsByLuckyDipId(10L)).thenReturn(List.of(7L));

        Set<Long> result = eligibilityService.getWinnerSelectionExcludedUserIds(10L);

        assertTrue(result.contains(7L));
    }
}
