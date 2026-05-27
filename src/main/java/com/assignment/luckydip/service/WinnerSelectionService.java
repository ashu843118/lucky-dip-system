package com.assignment.luckydip.service;

import com.assignment.luckydip.dto.response.WinnerSelectionResponse;
import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.entity.LuckyDipEntry;
import com.assignment.luckydip.entity.WinnerHistory;
import com.assignment.luckydip.enums.EntryStatus;
import com.assignment.luckydip.enums.LuckyDipStatus;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class WinnerSelectionService {

    private final LuckyDipRepository luckyDipRepository;
    private final LuckyDipEntryRepository luckyDipEntryRepository;
    private final WinnerHistoryRepository winnerHistoryRepository;
    private final LuckyDipLookupService luckyDipLookupService;
    private final EligibilityService eligibilityService;
    private final EligibilityCacheEvictionService eligibilityCacheEvictionService;
    private final Random random = new Random();

    @Transactional
    public WinnerSelectionResult selectWinner(Long luckyDipId) {
        log.info("Winner selection started for luckyDipId={}", luckyDipId);

        LuckyDip luckyDip = luckyDipLookupService.getLuckyDipOrThrow(luckyDipId);

        if (luckyDip.getStatus() == LuckyDipStatus.COMPLETED) {
            Optional<WinnerHistory> completedWinner = winnerHistoryRepository
                    .findByLuckyDipIdAndStatus(luckyDipId, WinnerStatus.CONFIRMED)
                    .stream()
                    .findFirst();
            if (completedWinner.isEmpty()) {
                throw new BusinessException("Lucky dip is completed but confirmed winner was not found");
            }
            WinnerHistory winner = completedWinner.get();
            log.info("Lucky dip already completed for luckyDipId={}, userId={}",
                    luckyDipId, winner.getUser().getId());
            return WinnerSelectionResult.builder()
                    .response(toResponse(winner, luckyDipId))
                    .message("Lucky dip already completed. Winner already finalized")
                    .build();
        }

        validateWinnerSelectionAllowed(luckyDip);

        Optional<WinnerHistory> confirmedWinner = winnerHistoryRepository
                .findByLuckyDipIdAndStatus(luckyDipId, WinnerStatus.CONFIRMED)
                .stream()
                .findFirst();

        if (confirmedWinner.isPresent()) {
            WinnerHistory winner = confirmedWinner.get();
            log.info("Confirmed winner already exists for luckyDipId={}, userId={}",
                    luckyDipId, winner.getUser().getId());
            return WinnerSelectionResult.builder()
                    .response(toResponse(winner, luckyDipId))
                    .message("Winner already finalized")
                    .build();
        }

        List<WinnerHistory> pendingWinners = winnerHistoryRepository
                .findByLuckyDipIdAndStatus(luckyDipId, WinnerStatus.PENDING_PAYMENT);

        if (!pendingWinners.isEmpty()) {
            WinnerHistory pending = pendingWinners.get(0);
            LocalDateTime now = LocalDateTime.now();

            if (pending.getPaymentExpiresAt().isAfter(now)) {
                log.info("Pending winner found for luckyDipId={}, userId={}, winnerHistoryId={}",
                        luckyDipId, pending.getUser().getId(), pending.getId());
                return WinnerSelectionResult.builder()
                        .response(toResponse(pending, luckyDipId))
                        .message("Payment pending")
                        .build();
            }

            expirePendingWinner(pending, luckyDip);
            luckyDip = luckyDipRepository.findById(luckyDipId).orElseThrow();
        }

        LuckyDipEntry selectedEntry = selectNextEligibleEntry(luckyDip);
        if (selectedEntry == null) {
            throw new BusinessException("No eligible user found for winner selection");
        }

        LocalDateTime now = LocalDateTime.now();
        selectedEntry.setStatus(EntryStatus.SELECTED_PENDING_PAYMENT);
        luckyDipEntryRepository.save(selectedEntry);

        WinnerHistory winnerHistory = WinnerHistory.builder()
                .luckyDip(luckyDip)
                .user(selectedEntry.getUser())
                .scoreAtSelection(selectedEntry.getScore())
                .status(WinnerStatus.PENDING_PAYMENT)
                .selectedAt(now)
                .paymentExpiresAt(now.plusMinutes(luckyDip.getPaymentExpiryMinutes()))
                .build();
        winnerHistory = winnerHistoryRepository.save(winnerHistory);
        eligibilityCacheEvictionService.evictSelectionCaches();

        luckyDip.setStatus(LuckyDipStatus.WINNER_PENDING_PAYMENT);
        luckyDipRepository.save(luckyDip);

        log.info("Winner selected for luckyDipId={}, userId={}, entryId={}, winnerHistoryId={}",
                luckyDipId, selectedEntry.getUser().getId(), selectedEntry.getId(), winnerHistory.getId());

        return WinnerSelectionResult.builder()
                .response(WinnerSelectionResponse.builder()
                        .luckyDipId(luckyDipId)
                        .userId(selectedEntry.getUser().getId())
                        .entryId(selectedEntry.getId())
                        .winnerHistoryId(winnerHistory.getId())
                        .score(selectedEntry.getScore())
                        .winnerStatus(WinnerStatus.PENDING_PAYMENT)
                        .paymentExpiresAt(winnerHistory.getPaymentExpiresAt())
                        .build())
                .message("Winner selected successfully")
                .build();
    }

    private void expirePendingWinner(WinnerHistory pending, LuckyDip luckyDip) {
        log.info("Expired pending winner marked expired for luckyDipId={}, userId={}, winnerHistoryId={}",
                luckyDip.getId(), pending.getUser().getId(), pending.getId());

        pending.setStatus(WinnerStatus.EXPIRED);
        winnerHistoryRepository.save(pending);
        eligibilityCacheEvictionService.evictSelectionCaches();

        LuckyDipEntry entry = luckyDipEntryRepository
                .findByLuckyDipIdAndUserId(luckyDip.getId(), pending.getUser().getId())
                .orElseThrow(() -> new BusinessException("Entry not found for expired winner"));
        entry.setStatus(EntryStatus.PAYMENT_EXPIRED);
        luckyDipEntryRepository.save(entry);

        luckyDip.setStatus(LuckyDipStatus.SCORING_COMPLETED);
        luckyDipRepository.save(luckyDip);
    }

    private LuckyDipEntry selectNextEligibleEntry(LuckyDip luckyDip) {
        Set<Long> excludedUserIds = eligibilityService
                .getWinnerSelectionExcludedUserIds(luckyDip.getId());

        List<LuckyDipEntry> eligible;
        if (excludedUserIds.isEmpty()) {
            eligible = luckyDipEntryRepository.findEligibleEntriesForWinnerSelection(
                    luckyDip.getId(), EntryStatus.REGISTERED);
        } else {
            eligible = luckyDipEntryRepository.findEligibleEntriesForWinnerSelectionExcludingUsers(
                    luckyDip.getId(), EntryStatus.REGISTERED, new ArrayList<>(excludedUserIds));
        }

        if (eligible.isEmpty()) {
            return null;
        }

        int maxScore = eligible.stream()
                .map(LuckyDipEntry::getScore)
                .max(Comparator.naturalOrder())
                .orElse(0);

        List<LuckyDipEntry> topScorers = eligible.stream()
                .filter(e -> e.getScore().equals(maxScore))
                .toList();

        if (topScorers.size() == 1) {
            return topScorers.get(0);
        }
        return topScorers.get(random.nextInt(topScorers.size()));
    }

    private void validateWinnerSelectionAllowed(LuckyDip luckyDip) {
        if (luckyDip.getStatus() != LuckyDipStatus.SCORING_COMPLETED
                && luckyDip.getStatus() != LuckyDipStatus.WINNER_PENDING_PAYMENT) {
            throw new BusinessException("Winner selection is allowed only after scoring is completed");
        }
    }

    private WinnerSelectionResponse toResponse(WinnerHistory winner, Long luckyDipId) {
        LuckyDipEntry entry = luckyDipEntryRepository
                .findByLuckyDipIdAndUserId(luckyDipId, winner.getUser().getId())
                .orElse(null);

        return WinnerSelectionResponse.builder()
                .luckyDipId(luckyDipId)
                .userId(winner.getUser().getId())
                .entryId(entry != null ? entry.getId() : null)
                .winnerHistoryId(winner.getId())
                .score(winner.getScoreAtSelection())
                .winnerStatus(winner.getStatus())
                .paymentExpiresAt(winner.getPaymentExpiresAt())
                .build();
    }

    @lombok.Data
    @lombok.Builder
    public static class WinnerSelectionResult {
        private WinnerSelectionResponse response;
        private String message;
    }
}
