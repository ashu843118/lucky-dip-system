package com.assignment.luckydip.dto.response;

import com.assignment.luckydip.enums.EntryStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterUserResponse {

    private Long luckyDipId;
    private Long userId;
    private Long entryId;
    private EntryStatus entryStatus;
}
