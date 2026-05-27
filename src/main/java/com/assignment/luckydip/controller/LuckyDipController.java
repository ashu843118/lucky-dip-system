package com.assignment.luckydip.controller;

import com.assignment.luckydip.dto.common.ApiResponse;
import com.assignment.luckydip.dto.request.CreateLuckyDipRequest;
import com.assignment.luckydip.dto.response.CreateLuckyDipResponse;
import com.assignment.luckydip.service.LuckyDipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lucky-dips")
@RequiredArgsConstructor
@Tag(name = "Lucky Dip Management", description = "Create and manage lucky dip lotteries")
public class LuckyDipController {

    private final LuckyDipService luckyDipService;

    @PostMapping
    @Operation(summary = "Create a new lucky dip lottery")
    public ResponseEntity<ApiResponse<CreateLuckyDipResponse>> createLuckyDip(
            @Valid @RequestBody CreateLuckyDipRequest request) {
        CreateLuckyDipResponse response = luckyDipService.createLuckyDip(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Lucky dip created successfully", response));
    }
}
