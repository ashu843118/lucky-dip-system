package com.assignment.luckydip.service;

import com.assignment.luckydip.dto.response.ScoreCalculationResponse;
import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.entity.LuckyDipEntry;
import com.assignment.luckydip.entity.UserIdentity;
import com.assignment.luckydip.enums.EntryStatus;
import com.assignment.luckydip.enums.LuckyDipStatus;
import com.assignment.luckydip.enums.ProfessionType;
import com.assignment.luckydip.enums.SalaryRange;
import com.assignment.luckydip.exception.BusinessException;
import com.assignment.luckydip.repository.LuckyDipEntryRepository;
import com.assignment.luckydip.repository.LuckyDipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScoreCalculationService {

    private static final Set<LuckyDipStatus> SCORE_ALREADY_COMPLETED_STATUSES = EnumSet.of(
            LuckyDipStatus.SCORING_COMPLETED,
            LuckyDipStatus.WINNER_PENDING_PAYMENT,
            LuckyDipStatus.COMPLETED);

    private final LuckyDipRepository luckyDipRepository;
    private final LuckyDipEntryRepository luckyDipEntryRepository;
    private final LuckyDipLookupService luckyDipLookupService;

    @Transactional
    public ScoreCalculationResponse calculateScores(Long luckyDipId) {
        log.info("Score calculation started for luckyDipId={}", luckyDipId);

        LuckyDip luckyDip = luckyDipLookupService.getLuckyDipOrThrow(luckyDipId);

        if (SCORE_ALREADY_COMPLETED_STATUSES.contains(luckyDip.getStatus())) {
            throw new BusinessException("Score calculation is already completed");
        }

        LocalDateTime now = LocalDateTime.now();

        if (!now.isAfter(luckyDip.getEndTime())) {
            throw new BusinessException("Cannot calculate score before lottery registration ends");
        }

        List<LuckyDipEntry> entries = luckyDipEntryRepository.findByLuckyDipIdAndStatusOrderByCreatedAtAsc(
                luckyDipId, EntryStatus.REGISTERED);

        int totalEntries = entries.size();
        LocalDateTime oneYearAgo = now.minusYears(1);

        for (int i = 0; i < entries.size(); i++) {
            LuckyDipEntry entry = entries.get(i);
            int rank = i + 1;
            int score = calculateEntryScore(entry, rank, totalEntries, oneYearAgo);
            entry.setScore(score);
            luckyDipEntryRepository.save(entry);
        }

        luckyDip.setStatus(LuckyDipStatus.SCORING_COMPLETED);
        luckyDipRepository.save(luckyDip);

        log.info("Score calculation completed for luckyDipId={}, totalScored={}", luckyDipId, entries.size());

        return ScoreCalculationResponse.builder()
                .luckyDipId(luckyDipId)
                .totalScored(entries.size())
                .build();
    }

    int calculateEntryScore(LuckyDipEntry entry, int rank, int totalEntries, LocalDateTime oneYearAgo) {
        UserIdentity user = entry.getUser();
        int baseScore = 50;
        int professionScore = professionScore(user.getProfessionType());
        int salaryScore = salaryScore(user.getSalaryRange());
        int ageScore = ageScore(user.getAge());
        long participationCount = luckyDipEntryRepository.countByUserIdAndCreatedAtAfter(
                user.getId(), oneYearAgo);
        int participationScore = (int) Math.min(participationCount * 2, 20);
        int entryTimeScore = entryTimeScore(rank, totalEntries);
        return baseScore + professionScore + salaryScore + ageScore + participationScore + entryTimeScore;
    }

    static int professionScore(ProfessionType professionType) {
        return switch (professionType) {
            case UNEMPLOYED -> 40;
            case STUDENT -> 25;
            case PRIVATE_EMPLOYEE -> 10;
            case GOVERNMENT_EMPLOYEE -> 5;
            case BUSINESS -> 5;
            case OTHER -> 0;
        };
    }

    static int salaryScore(SalaryRange salaryRange) {
        return switch (salaryRange) {
            case NO_INCOME -> 30;
            case LOW -> 25;
            case MEDIUM -> 10;
            case HIGH -> -10;
        };
    }

    static int ageScore(int age) {
        if (age <= 25) {
            return 20;
        } else if (age <= 35) {
            return 15;
        } else if (age <= 50) {
            return 5;
        }
        return 0;
    }

    static int entryTimeScore(int rank, int totalEntries) {
        if (totalEntries <= 1) {
            return 20;
        }
        return 10 + ((totalEntries - rank) * 10) / (totalEntries - 1);
    }
}
