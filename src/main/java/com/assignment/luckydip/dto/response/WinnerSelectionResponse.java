package com.assignment.luckydip.dto.response;

import com.assignment.luckydip.enums.WinnerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WinnerSelectionResponse {

    private Long luckyDipId;
    private Long userId;
    private Long entryId;
    private Long winnerHistoryId;
    private Integer score;
    private WinnerStatus winnerStatus;
    private LocalDateTime paymentExpiresAt;
}
