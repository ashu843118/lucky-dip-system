package com.assignment.luckydip.controller;

import com.assignment.luckydip.dto.common.ApiResponse;
import com.assignment.luckydip.dto.request.RegisterUserRequest;
import com.assignment.luckydip.dto.response.RegisterUserResponse;
import com.assignment.luckydip.service.RegistrationService;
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
@RequestMapping("/api/v1/lucky-dips/{luckyDipId}/users")
@RequiredArgsConstructor
@Tag(name = "User Registration", description = "Register users for a lucky dip lottery")
public class UserRegistrationController {

    private final RegistrationService registrationService;

    @PostMapping
    @Operation(summary = "Register user for a lucky dip")
    public ResponseEntity<ApiResponse<RegisterUserResponse>> registerUser(
            @PathVariable Long luckyDipId,
            @Valid @RequestBody RegisterUserRequest request) {
        RegistrationService.RegistrationResult result = registrationService.registerUser(luckyDipId, request);
        String message;
        if (result.isDuplicate()) {
            message = result.isIneligibleDueToRecentWin()
                    ? "User is ineligible because they were selected in one of the last 5 lucky dips"
                    : "User already registered for this lucky dip";
        } else if (result.isIneligibleDueToRecentWin()) {
            message = "User is ineligible because they were selected in one of the last 5 lucky dips";
        } else {
            message = "User registered successfully";
        }
        return ResponseEntity.ok(ApiResponse.success(message, result.getResponse()));
    }
}
