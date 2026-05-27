package com.assignment.luckydip.controller;

import com.assignment.luckydip.dto.common.ApiResponse;
import com.assignment.luckydip.dto.request.PaymentStatusRequest;
import com.assignment.luckydip.dto.response.PaymentStatusResponse;
import com.assignment.luckydip.enums.PaymentStatus;
import com.assignment.luckydip.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lucky-dips/{luckyDipId}/payments")
@RequiredArgsConstructor
@Tag(name = "Payment Management", description = "Update payment status for selected winner")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/status")
    @Operation(summary = "Update payment status for pending winner")
    public ResponseEntity<ApiResponse<PaymentStatusResponse>> updatePaymentStatus(
            @PathVariable Long luckyDipId,
            @Valid @RequestBody PaymentStatusRequest request) {
        PaymentStatusResponse response = paymentService.updatePaymentStatus(luckyDipId, request);
        String message = request.getStatus() == PaymentStatus.SUCCESS
                ? "Payment completed successfully"
                : "Payment failed";
        return ResponseEntity.ok(ApiResponse.success(message, response));
    }
}
