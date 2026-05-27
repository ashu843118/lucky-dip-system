package com.assignment.luckydip.controller;

import com.assignment.luckydip.dto.common.ApiResponse;
import com.assignment.luckydip.dto.response.WinnerSelectionResponse;
import com.assignment.luckydip.service.WinnerSelectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lucky-dips/{luckyDipId}/winner")
@RequiredArgsConstructor
@Tag(name = "Winner Selection", description = "Select or return winner for a lucky dip")
public class WinnerController {

    private final WinnerSelectionService winnerSelectionService;

    @PostMapping
    @Operation(summary = "Select winner for a lucky dip")
    public ResponseEntity<ApiResponse<WinnerSelectionResponse>> selectWinner(
            @PathVariable Long luckyDipId) {
        WinnerSelectionService.WinnerSelectionResult result = winnerSelectionService.selectWinner(luckyDipId);
        return ResponseEntity.ok(ApiResponse.success(result.getMessage(), result.getResponse()));
    }
}
