package com.assignment.luckydip.service;

import com.assignment.luckydip.dto.request.PaymentStatusRequest;
import com.assignment.luckydip.dto.response.PaymentStatusResponse;
import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.entity.LuckyDipEntry;
import com.assignment.luckydip.entity.WinnerHistory;
import com.assignment.luckydip.enums.EntryStatus;
import com.assignment.luckydip.enums.LuckyDipStatus;
import com.assignment.luckydip.enums.PaymentStatus;
import com.assignment.luckydip.enums.WinnerStatus;
import com.assignment.luckydip.exception.BusinessException;
import com.assignment.luckydip.repository.LuckyDipEntryRepository;
import com.assignment.luckydip.repository.LuckyDipRepository;
import com.assignment.luckydip.repository.WinnerHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final LuckyDipRepository luckyDipRepository;
    private final LuckyDipEntryRepository luckyDipEntryRepository;
    private final WinnerHistoryRepository winnerHistoryRepository;
    private final LuckyDipLookupService luckyDipLookupService;
    private final EligibilityCacheEvictionService eligibilityCacheEvictionService;

    @Transactional
    public PaymentStatusResponse updatePaymentStatus(Long luckyDipId, PaymentStatusRequest request) {
        luckyDipLookupService.getLuckyDipOrThrow(luckyDipId);

        WinnerHistory winnerHistory = winnerHistoryRepository
                .findByLuckyDipIdAndUserIdAndStatus(luckyDipId, request.getUserId(), WinnerStatus.PENDING_PAYMENT)
                .orElseThrow(() -> new BusinessException("No pending payment found for this user and lottery"));

        LuckyDip luckyDip = winnerHistory.getLuckyDip();
        LuckyDipEntry entry = luckyDipEntryRepository
                .findByLuckyDipIdAndUserId(luckyDipId, request.getUserId())
                .orElseThrow(() -> new BusinessException("Entry not found for user"));

        PaymentStatusResponse response;
        if (request.getStatus() == PaymentStatus.SUCCESS) {
            response = handlePaymentSuccess(luckyDipId, request.getUserId(), winnerHistory, entry, luckyDip);
        } else {
            response = handlePaymentFailed(luckyDipId, request.getUserId(), winnerHistory, entry, luckyDip);
        }
        eligibilityCacheEvictionService.evictSelectionCaches();
        return response;
    }

    private PaymentStatusResponse handlePaymentSuccess(
            Long luckyDipId, Long userId, WinnerHistory winnerHistory,
            LuckyDipEntry entry, LuckyDip luckyDip) {

        if (winnerHistoryRepository.existsByLuckyDipIdAndStatus(luckyDipId, WinnerStatus.CONFIRMED)) {
            throw new BusinessException("Winner already confirmed for this lottery");
        }

        LocalDateTime now = LocalDateTime.now();
        winnerHistory.setStatus(WinnerStatus.CONFIRMED);
        winnerHistory.setPaymentCompletedAt(now);
        winnerHistoryRepository.save(winnerHistory);

        entry.setStatus(EntryStatus.PAYMENT_SUCCESS);
        luckyDipEntryRepository.save(entry);

        luckyDip.setStatus(LuckyDipStatus.COMPLETED);
        luckyDipRepository.save(luckyDip);

        log.info("Payment success for luckyDipId={}, userId={}", luckyDipId, userId);

        return PaymentStatusResponse.builder()
                .luckyDipId(luckyDipId)
                .userId(userId)
                .winnerStatus(WinnerStatus.CONFIRMED)
                .entryStatus(EntryStatus.PAYMENT_SUCCESS)
                .luckyDipStatus(LuckyDipStatus.COMPLETED)
                .build();
    }

    private PaymentStatusResponse handlePaymentFailed(
            Long luckyDipId, Long userId, WinnerHistory winnerHistory,
            LuckyDipEntry entry, LuckyDip luckyDip) {

        winnerHistory.setStatus(WinnerStatus.FAILED);
        winnerHistoryRepository.save(winnerHistory);

        entry.setStatus(EntryStatus.PAYMENT_FAILED);
        luckyDipEntryRepository.save(entry);

        luckyDip.setStatus(LuckyDipStatus.SCORING_COMPLETED);
        luckyDipRepository.save(luckyDip);

        log.info("Payment failed for luckyDipId={}, userId={}", luckyDipId, userId);

        return PaymentStatusResponse.builder()
                .luckyDipId(luckyDipId)
                .userId(userId)
                .winnerStatus(WinnerStatus.FAILED)
                .entryStatus(EntryStatus.PAYMENT_FAILED)
                .luckyDipStatus(LuckyDipStatus.SCORING_COMPLETED)
                .build();
    }
}
