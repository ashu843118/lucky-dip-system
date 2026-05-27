package com.assignment.luckydip.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateLuckyDipRequest {

    @NotBlank(message = "name is required")
    private String name;

    private String description;

    @NotNull(message = "startTime is required")
    private LocalDateTime startTime;

    @NotNull(message = "endTime is required")
    private LocalDateTime endTime;

    @NotNull(message = "paymentExpiryMinutes is required")
    @Positive(message = "paymentExpiryMinutes must be positive")
    private Integer paymentExpiryMinutes;
}
