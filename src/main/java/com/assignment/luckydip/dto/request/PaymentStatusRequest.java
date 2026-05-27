package com.assignment.luckydip.dto.request;

import com.assignment.luckydip.enums.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PaymentStatusRequest {

    @NotNull(message = "userId is required")
    private Long userId;

    @NotNull(message = "status is required")
    private PaymentStatus status;
}
