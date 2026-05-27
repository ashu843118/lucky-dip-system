package com.assignment.luckydip.service;

import com.assignment.luckydip.dto.request.CreateLuckyDipRequest;
import com.assignment.luckydip.exception.BusinessException;
import com.assignment.luckydip.repository.LuckyDipRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class LuckyDipServiceTest {

    @Mock
    private LuckyDipRepository luckyDipRepository;

    @InjectMocks
    private LuckyDipService luckyDipService;

    @Test
    void createLuckyDipWithInvalidEndTimeFails() {
        CreateLuckyDipRequest request = new CreateLuckyDipRequest();
        request.setName("Daily Dip");
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        request.setStartTime(time);
        request.setEndTime(time);
        request.setPaymentExpiryMinutes(5);

        assertThrows(BusinessException.class, () -> luckyDipService.createLuckyDip(request));
        verify(luckyDipRepository, never()).save(any());
    }
}
