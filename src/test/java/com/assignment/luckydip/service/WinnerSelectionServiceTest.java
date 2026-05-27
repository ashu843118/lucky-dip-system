package com.assignment.luckydip.service;

import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.entity.LuckyDipEntry;
import com.assignment.luckydip.entity.UserIdentity;
import com.assignment.luckydip.entity.WinnerHistory;
import com.assignment.luckydip.enums.EntryStatus;
import com.assignment.luckydip.enums.LuckyDipStatus;
import com.assignment.luckydip.enums.WinnerStatus;
import com.assignment.luckydip.repository.LuckyDipEntryRepository;
import com.assignment.luckydip.repository.LuckyDipRepository;
import com.assignment.luckydip.exception.BusinessException;
import com.assignment.luckydip.repository.WinnerHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WinnerSelectionServiceTest {

    @Mock
    private LuckyDipRepository luckyDipRepository;
    @Mock
    private LuckyDipEntryRepository luckyDipEntryRepository;
    @Mock
    private WinnerHistoryRepository winnerHistoryRepository;
    @Mock
    private LuckyDipLookupService luckyDipLookupService;
    @Mock
    private EligibilityService eligibilityService;
    @Mock
    private EligibilityCacheEvictionService eligibilityCacheEvictionService;

    @InjectMocks
    private WinnerSelectionService winnerSelectionService;

    private LuckyDip luckyDip;
    private UserIdentity eligibleUser;
    private UserIdentity excludedUser;
    private LuckyDipEntry eligibleEntry;
    private LuckyDipEntry excludedEntry;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(winnerSelectionService, "random", new java.util.Random(0));

        luckyDip = LuckyDip.builder()
                .id(1L)
                .status(LuckyDipStatus.SCORING_COMPLETED)
                .paymentExpiryMinutes(5)
                .build();

        eligibleUser = UserIdentity.builder().id(1L).build();
        excludedUser = UserIdentity.builder().id(2L).build();

        eligibleEntry = LuckyDipEntry.builder()
                .id(10L)
                .luckyDip(luckyDip)
                .user(eligibleUser)
                .score(200)
                .status(EntryStatus.REGISTERED)
                .build();

        excludedEntry = LuckyDipEntry.builder()
                .id(11L)
                .luckyDip(luckyDip)
                .user(excludedUser)
                .score(250)
                .status(EntryStatus.REGISTERED)
                .build();
    }

    @Test
    void winnerSelectionExcludesLastFiveCompletedLotteryConfirmedWinners() {
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.CONFIRMED))
                .thenReturn(List.of());
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.PENDING_PAYMENT))
                .thenReturn(List.of());
        when(eligibilityService.getWinnerSelectionExcludedUserIds(1L))
                .thenReturn(Set.of(2L));
        when(luckyDipEntryRepository.findEligibleEntriesForWinnerSelectionExcludingUsers(
                1L, EntryStatus.REGISTERED, List.of(2L)))
                .thenReturn(List.of(eligibleEntry));
        when(luckyDipEntryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(winnerHistoryRepository.save(any())).thenAnswer(inv -> {
            WinnerHistory wh = inv.getArgument(0);
            wh.setId(50L);
            return wh;
        });
        when(luckyDipRepository.save(any())).thenReturn(luckyDip);

        var result = winnerSelectionService.selectWinner(1L);

        assertEquals(1L, result.getResponse().getUserId());
        verify(luckyDipEntryRepository).findEligibleEntriesForWinnerSelectionExcludingUsers(
                1L, EntryStatus.REGISTERED, List.of(2L));
    }

    @Test
    void winnerSelectionDoesNotReselectFailedUserForSameLottery() {
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.CONFIRMED))
                .thenReturn(List.of());
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.PENDING_PAYMENT))
                .thenReturn(List.of());
        when(eligibilityService.getWinnerSelectionExcludedUserIds(1L))
                .thenReturn(Set.of());
        when(luckyDipEntryRepository.findEligibleEntriesForWinnerSelection(1L, EntryStatus.REGISTERED))
                .thenReturn(List.of(eligibleEntry));
        when(luckyDipEntryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(winnerHistoryRepository.save(any())).thenAnswer(inv -> {
            WinnerHistory wh = inv.getArgument(0);
            wh.setId(60L);
            return wh;
        });
        when(luckyDipRepository.save(any())).thenReturn(luckyDip);

        var result = winnerSelectionService.selectWinner(1L);

        assertEquals(1L, result.getResponse().getUserId());
        verify(luckyDipEntryRepository).findEligibleEntriesForWinnerSelection(1L, EntryStatus.REGISTERED);
        verify(luckyDipEntryRepository, never()).save(argThat(e ->
                ((LuckyDipEntry) e).getUser().getId().equals(2L)
                        && ((LuckyDipEntry) e).getStatus() == EntryStatus.SELECTED_PENDING_PAYMENT));
    }

    @Test
    void expiredPendingWinnerIsMarkedExpiredAndNextUserIsSelected() {
        WinnerHistory pending = WinnerHistory.builder()
                .id(5L)
                .luckyDip(luckyDip)
                .user(excludedUser)
                .scoreAtSelection(250)
                .status(WinnerStatus.PENDING_PAYMENT)
                .paymentExpiresAt(LocalDateTime.now().minusMinutes(1))
                .build();

        LuckyDipEntry pendingEntry = LuckyDipEntry.builder()
                .id(11L)
                .luckyDip(luckyDip)
                .user(excludedUser)
                .status(EntryStatus.SELECTED_PENDING_PAYMENT)
                .build();

        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.CONFIRMED))
                .thenReturn(List.of());
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.PENDING_PAYMENT))
                .thenReturn(List.of(pending));
        when(luckyDipEntryRepository.findByLuckyDipIdAndUserId(1L, 2L))
                .thenReturn(Optional.of(pendingEntry));
        when(luckyDipRepository.findById(1L)).thenReturn(Optional.of(luckyDip));
        when(eligibilityService.getWinnerSelectionExcludedUserIds(1L))
                .thenReturn(Set.of());
        when(luckyDipEntryRepository.findEligibleEntriesForWinnerSelection(1L, EntryStatus.REGISTERED))
                .thenReturn(List.of(eligibleEntry));
        when(luckyDipEntryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(winnerHistoryRepository.save(any())).thenAnswer(inv -> {
            WinnerHistory wh = inv.getArgument(0);
            if (wh.getId() == null) {
                wh.setId(99L);
            }
            return wh;
        });
        when(luckyDipRepository.save(any())).thenReturn(luckyDip);

        var result = winnerSelectionService.selectWinner(1L);

        assertEquals(WinnerStatus.EXPIRED, pending.getStatus());
        assertEquals(EntryStatus.PAYMENT_EXPIRED, pendingEntry.getStatus());
        assertEquals(1L, result.getResponse().getUserId());
        assertEquals("Winner selected successfully", result.getMessage());
    }

    @Test
    void winnerSelectionIgnoresIneligibleEntries() {
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.CONFIRMED))
                .thenReturn(List.of());
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.PENDING_PAYMENT))
                .thenReturn(List.of());
        when(eligibilityService.getWinnerSelectionExcludedUserIds(1L))
                .thenReturn(Set.of());
        when(luckyDipEntryRepository.findEligibleEntriesForWinnerSelection(1L, EntryStatus.REGISTERED))
                .thenReturn(List.of(eligibleEntry));
        when(luckyDipEntryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(winnerHistoryRepository.save(any())).thenAnswer(inv -> {
            WinnerHistory wh = inv.getArgument(0);
            wh.setId(70L);
            return wh;
        });
        when(luckyDipRepository.save(any())).thenReturn(luckyDip);

        var result = winnerSelectionService.selectWinner(1L);

        assertEquals(1L, result.getResponse().getUserId());
        verify(luckyDipEntryRepository).findEligibleEntriesForWinnerSelection(1L, EntryStatus.REGISTERED);
        verify(luckyDipEntryRepository, never()).findEligibleEntriesForWinnerSelection(1L, EntryStatus.INELIGIBLE);
    }

    @Test
    void completedLuckyDipReturnsConfirmedWinnerWithoutNewSelection() {
        luckyDip.setStatus(LuckyDipStatus.COMPLETED);
        WinnerHistory confirmed = WinnerHistory.builder()
                .id(20L)
                .luckyDip(luckyDip)
                .user(eligibleUser)
                .scoreAtSelection(200)
                .status(WinnerStatus.CONFIRMED)
                .paymentExpiresAt(LocalDateTime.now().plusMinutes(5))
                .selectedAt(LocalDateTime.now())
                .build();

        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.CONFIRMED))
                .thenReturn(List.of(confirmed));
        when(luckyDipEntryRepository.findByLuckyDipIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(eligibleEntry));

        var result = winnerSelectionService.selectWinner(1L);

        assertEquals("Lucky dip already completed. Winner already finalized", result.getMessage());
        assertEquals(1L, result.getResponse().getUserId());
        verify(winnerHistoryRepository, never()).save(any());
        verify(luckyDipEntryRepository, never()).save(any());
    }

    @Test
    void completedLuckyDipWithoutConfirmedWinnerThrowsBusinessException() {
        luckyDip.setStatus(LuckyDipStatus.COMPLETED);

        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.CONFIRMED))
                .thenReturn(List.of());

        assertThrows(BusinessException.class, () -> winnerSelectionService.selectWinner(1L));
        verify(winnerHistoryRepository, never()).save(any());
    }

    @Test
    void ifPendingWinnerHasNotExpiredNextWinnerIsNotSelected() {
        WinnerHistory pending = WinnerHistory.builder()
                .id(5L)
                .luckyDip(luckyDip)
                .user(excludedUser)
                .scoreAtSelection(250)
                .status(WinnerStatus.PENDING_PAYMENT)
                .paymentExpiresAt(LocalDateTime.now().plusMinutes(10))
                .selectedAt(LocalDateTime.now())
                .build();

        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.CONFIRMED))
                .thenReturn(List.of());
        when(winnerHistoryRepository.findByLuckyDipIdAndStatus(1L, WinnerStatus.PENDING_PAYMENT))
                .thenReturn(List.of(pending));
        when(luckyDipEntryRepository.findByLuckyDipIdAndUserId(1L, 2L))
                .thenReturn(Optional.of(excludedEntry));

        var result = winnerSelectionService.selectWinner(1L);

        assertEquals("Payment pending", result.getMessage());
        assertEquals(2L, result.getResponse().getUserId());
        verify(luckyDipEntryRepository, never()).findEligibleEntriesForWinnerSelection(any(), any());
    }
}
