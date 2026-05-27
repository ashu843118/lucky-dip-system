package com.assignment.luckydip.dto.response;

import com.assignment.luckydip.enums.LuckyDipStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateLuckyDipResponse {

    private Long luckyDipId;
    private String name;
    private LuckyDipStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer paymentExpiryMinutes;
}
