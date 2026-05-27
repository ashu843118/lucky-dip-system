package com.assignment.luckydip.dto.response;

import com.assignment.luckydip.enums.EntryStatus;
import com.assignment.luckydip.enums.LuckyDipStatus;
import com.assignment.luckydip.enums.WinnerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentStatusResponse {

    private Long luckyDipId;
    private Long userId;
    private WinnerStatus winnerStatus;
    private EntryStatus entryStatus;
    private LuckyDipStatus luckyDipStatus;
}
