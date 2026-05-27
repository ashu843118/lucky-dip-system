package com.assignment.luckydip.service;

import com.assignment.luckydip.dto.request.PaymentStatusRequest;
import com.assignment.luckydip.dto.response.PaymentStatusResponse;
import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.entity.LuckyDipEntry;
import com.assignment.luckydip.entity.UserIdentity;
import com.assignment.luckydip.entity.WinnerHistory;
import com.assignment.luckydip.enums.*;
import com.assignment.luckydip.repository.LuckyDipEntryRepository;
import com.assignment.luckydip.repository.LuckyDipRepository;
import com.assignment.luckydip.repository.WinnerHistoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private LuckyDipRepository luckyDipRepository;
    @Mock
    private LuckyDipEntryRepository luckyDipEntryRepository;
    @Mock
    private WinnerHistoryRepository winnerHistoryRepository;
    @Mock
    private LuckyDipLookupService luckyDipLookupService;
    @Mock
    private EligibilityCacheEvictionService eligibilityCacheEvictionService;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void paymentSuccessFinalizesWinnerAndLottery() {
        LuckyDip luckyDip = LuckyDip.builder().id(1L).status(LuckyDipStatus.WINNER_PENDING_PAYMENT).build();
        UserIdentity user = UserIdentity.builder().id(5L).build();
        WinnerHistory winnerHistory = WinnerHistory.builder()
                .luckyDip(luckyDip)
                .user(user)
                .status(WinnerStatus.PENDING_PAYMENT)
                .build();
        LuckyDipEntry entry = LuckyDipEntry.builder()
                .luckyDip(luckyDip)
                .user(user)
                .status(EntryStatus.SELECTED_PENDING_PAYMENT)
                .build();

        PaymentStatusRequest request = new PaymentStatusRequest();
        request.setUserId(5L);
        request.setStatus(PaymentStatus.SUCCESS);

        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(winnerHistoryRepository.findByLuckyDipIdAndUserIdAndStatus(1L, 5L, WinnerStatus.PENDING_PAYMENT))
                .thenReturn(Optional.of(winnerHistory));
        when(luckyDipEntryRepository.findByLuckyDipIdAndUserId(1L, 5L))
                .thenReturn(Optional.of(entry));
        when(winnerHistoryRepository.existsByLuckyDipIdAndStatus(1L, WinnerStatus.CONFIRMED))
                .thenReturn(false);

        PaymentStatusResponse response = paymentService.updatePaymentStatus(1L, request);

        assertEquals(WinnerStatus.CONFIRMED, winnerHistory.getStatus());
        assertNotNull(winnerHistory.getPaymentCompletedAt());
        assertEquals(EntryStatus.PAYMENT_SUCCESS, entry.getStatus());
        assertEquals(LuckyDipStatus.COMPLETED, luckyDip.getStatus());
        assertEquals(WinnerStatus.CONFIRMED, response.getWinnerStatus());
    }

    @Test
    void paymentFailedMarksUserFailedAndAllowsNextWinnerSelection() {
        LuckyDip luckyDip = LuckyDip.builder().id(1L).status(LuckyDipStatus.WINNER_PENDING_PAYMENT).build();
        UserIdentity user = UserIdentity.builder().id(5L).build();
        WinnerHistory winnerHistory = WinnerHistory.builder()
                .luckyDip(luckyDip)
                .user(user)
                .status(WinnerStatus.PENDING_PAYMENT)
                .build();
        LuckyDipEntry entry = LuckyDipEntry.builder()
                .luckyDip(luckyDip)
                .user(user)
                .status(EntryStatus.SELECTED_PENDING_PAYMENT)
                .build();

        PaymentStatusRequest request = new PaymentStatusRequest();
        request.setUserId(5L);
        request.setStatus(PaymentStatus.FAILED);

        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(winnerHistoryRepository.findByLuckyDipIdAndUserIdAndStatus(1L, 5L, WinnerStatus.PENDING_PAYMENT))
                .thenReturn(Optional.of(winnerHistory));
        when(luckyDipEntryRepository.findByLuckyDipIdAndUserId(1L, 5L))
                .thenReturn(Optional.of(entry));

        PaymentStatusResponse response = paymentService.updatePaymentStatus(1L, request);

        assertEquals(WinnerStatus.FAILED, winnerHistory.getStatus());
        assertEquals(EntryStatus.PAYMENT_FAILED, entry.getStatus());
        assertEquals(LuckyDipStatus.SCORING_COMPLETED, luckyDip.getStatus());
        assertEquals(WinnerStatus.FAILED, response.getWinnerStatus());
    }
}
