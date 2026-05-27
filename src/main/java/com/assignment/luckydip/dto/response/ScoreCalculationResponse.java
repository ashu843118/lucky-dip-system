package com.assignment.luckydip.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoreCalculationResponse {

    private Long luckyDipId;
    private int totalScored;
}
