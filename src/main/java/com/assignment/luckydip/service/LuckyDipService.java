package com.assignment.luckydip.service;

import com.assignment.luckydip.dto.request.CreateLuckyDipRequest;
import com.assignment.luckydip.dto.response.CreateLuckyDipResponse;
import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.enums.LuckyDipStatus;
import com.assignment.luckydip.exception.BusinessException;
import com.assignment.luckydip.repository.LuckyDipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LuckyDipService {

    private final LuckyDipRepository luckyDipRepository;

    @Transactional
    public CreateLuckyDipResponse createLuckyDip(CreateLuckyDipRequest request) {
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BusinessException("endTime must be after startTime");
        }

        LuckyDip luckyDip = LuckyDip.builder()
                .name(request.getName())
                .description(request.getDescription())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .paymentExpiryMinutes(request.getPaymentExpiryMinutes())
                .status(LuckyDipStatus.OPEN)
                .build();

        luckyDip = luckyDipRepository.save(luckyDip);
        log.info("Lucky dip created with luckyDipId={}", luckyDip.getId());

        return CreateLuckyDipResponse.builder()
                .luckyDipId(luckyDip.getId())
                .name(luckyDip.getName())
                .status(luckyDip.getStatus())
                .startTime(luckyDip.getStartTime())
                .endTime(luckyDip.getEndTime())
                .paymentExpiryMinutes(luckyDip.getPaymentExpiryMinutes())
                .build();
    }
}
