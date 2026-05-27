package com.assignment.luckydip.service;

import com.assignment.luckydip.dto.response.ScoreCalculationResponse;
import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.entity.LuckyDipEntry;
import com.assignment.luckydip.entity.UserIdentity;
import com.assignment.luckydip.enums.*;
import com.assignment.luckydip.exception.BusinessException;
import com.assignment.luckydip.repository.LuckyDipEntryRepository;
import com.assignment.luckydip.repository.LuckyDipRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScoreCalculationServiceTest {

    @Mock
    private LuckyDipRepository luckyDipRepository;
    @Mock
    private LuckyDipEntryRepository luckyDipEntryRepository;
    @Mock
    private LuckyDipLookupService luckyDipLookupService;

    @InjectMocks
    private ScoreCalculationService scoreCalculationService;

    @Test
    void scoreCalculationBeforeEndTimeFails() {
        LuckyDip luckyDip = LuckyDip.builder()
                .id(1L)
                .endTime(LocalDateTime.now().plusHours(1))
                .build();
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);

        assertThrows(BusinessException.class, () -> scoreCalculationService.calculateScores(1L));
    }

    @Test
    void scoreCalculationWorksCorrectly() {
        LuckyDip luckyDip = LuckyDip.builder()
                .id(1L)
                .endTime(LocalDateTime.now().minusHours(1))
                .status(LuckyDipStatus.OPEN)
                .build();

        UserIdentity user = UserIdentity.builder()
                .id(1L)
                .age(22)
                .professionType(ProfessionType.UNEMPLOYED)
                .salaryRange(SalaryRange.NO_INCOME)
                .build();

        LuckyDipEntry entry = LuckyDipEntry.builder()
                .id(10L)
                .luckyDip(luckyDip)
                .user(user)
                .status(EntryStatus.REGISTERED)
                .build();

        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(luckyDipEntryRepository.findByLuckyDipIdAndStatusOrderByCreatedAtAsc(1L, EntryStatus.REGISTERED))
                .thenReturn(List.of(entry));
        when(luckyDipEntryRepository.countByUserIdAndCreatedAtAfter(eq(1L), any()))
                .thenReturn(2L);
        when(luckyDipRepository.save(any())).thenReturn(luckyDip);

        ScoreCalculationResponse response = scoreCalculationService.calculateScores(1L);

        assertEquals(1, response.getTotalScored());
        // base 50 + unemployed 40 + no_income 30 + age 20 + participation 4 + entryTime 20 = 164
        assertEquals(164, entry.getScore());
        assertEquals(LuckyDipStatus.SCORING_COMPLETED, luckyDip.getStatus());
    }

    @Test
    void scoreCalculationIsIdempotentWhenAlreadyCompleted() {
        LuckyDip luckyDip = LuckyDip.builder()
                .id(1L)
                .endTime(LocalDateTime.now().minusHours(1))
                .status(LuckyDipStatus.SCORING_COMPLETED)
                .build();
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> scoreCalculationService.calculateScores(1L));

        assertEquals("Score calculation is already completed", ex.getMessage());
        verify(luckyDipEntryRepository, never()).findByLuckyDipIdAndStatusOrderByCreatedAtAsc(any(), any());
        verify(luckyDipRepository, never()).save(any());
    }

    @Test
    void entryTimeScoreForSingleEntryIsTwenty() {
        assertEquals(20, ScoreCalculationService.entryTimeScore(1, 1));
    }

    @Test
    void scoreCalculationIgnoresIneligibleEntries() {
        LuckyDip luckyDip = LuckyDip.builder()
                .id(1L)
                .endTime(LocalDateTime.now().minusHours(1))
                .status(LuckyDipStatus.OPEN)
                .build();

        UserIdentity registeredUser = UserIdentity.builder()
                .id(1L)
                .age(30)
                .professionType(ProfessionType.OTHER)
                .salaryRange(SalaryRange.MEDIUM)
                .build();

        LuckyDipEntry registeredEntry = LuckyDipEntry.builder()
                .id(10L)
                .luckyDip(luckyDip)
                .user(registeredUser)
                .status(EntryStatus.REGISTERED)
                .build();

        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(luckyDipEntryRepository.findByLuckyDipIdAndStatusOrderByCreatedAtAsc(1L, EntryStatus.REGISTERED))
                .thenReturn(List.of(registeredEntry));
        when(luckyDipEntryRepository.countByUserIdAndCreatedAtAfter(eq(1L), any()))
                .thenReturn(0L);
        when(luckyDipRepository.save(any())).thenReturn(luckyDip);

        ScoreCalculationResponse response = scoreCalculationService.calculateScores(1L);

        assertEquals(1, response.getTotalScored());
        verify(luckyDipEntryRepository).findByLuckyDipIdAndStatusOrderByCreatedAtAsc(1L, EntryStatus.REGISTERED);
        verify(luckyDipEntryRepository, never()).findByLuckyDipIdAndStatusOrderByCreatedAtAsc(1L, EntryStatus.INELIGIBLE);
    }

    @Test
    void entryTimeScoreForMultipleEntries() {
        assertEquals(20, ScoreCalculationService.entryTimeScore(1, 3));
        assertEquals(15, ScoreCalculationService.entryTimeScore(2, 3));
        assertEquals(10, ScoreCalculationService.entryTimeScore(3, 3));
    }
}
