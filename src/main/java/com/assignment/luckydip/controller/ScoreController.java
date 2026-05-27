package com.assignment.luckydip.controller;

import com.assignment.luckydip.dto.common.ApiResponse;
import com.assignment.luckydip.dto.response.ScoreCalculationResponse;
import com.assignment.luckydip.service.ScoreCalculationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lucky-dips/{luckyDipId}/score")
@RequiredArgsConstructor
@Tag(name = "Score Management", description = "Calculate scores for lucky dip participants")
public class ScoreController {

    private final ScoreCalculationService scoreCalculationService;

    @PostMapping
    @Operation(summary = "Calculate scores for registered users")
    public ResponseEntity<ApiResponse<ScoreCalculationResponse>> calculateScores(
            @PathVariable Long luckyDipId) {
        ScoreCalculationResponse response = scoreCalculationService.calculateScores(luckyDipId);
        return ResponseEntity.ok(ApiResponse.success("Scores calculated successfully", response));
    }
}
