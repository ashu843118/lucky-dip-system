package com.assignment.luckydip.service;

import com.assignment.luckydip.config.LuckyDipProperties;
import com.assignment.luckydip.dto.request.RegisterUserRequest;
import com.assignment.luckydip.dto.response.RegisterUserResponse;
import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.entity.LuckyDipEntry;
import com.assignment.luckydip.entity.UserIdentity;
import com.assignment.luckydip.enums.EntryStatus;
import com.assignment.luckydip.enums.LuckyDipStatus;
import com.assignment.luckydip.exception.BusinessException;
import com.assignment.luckydip.repository.LuckyDipEntryRepository;
import com.assignment.luckydip.repository.UserIdentityRepository;
import com.assignment.luckydip.util.AadhaarHashUtil;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final LuckyDipLookupService luckyDipLookupService;
    private final UserIdentityRepository userIdentityRepository;
    private final LuckyDipEntryRepository luckyDipEntryRepository;
    private final LuckyDipProperties luckyDipProperties;
    private final EligibilityService eligibilityService;

    @Transactional
    public RegistrationResult registerUser(Long luckyDipId, RegisterUserRequest request) {
        log.info("User registration started for luckyDipId={}", luckyDipId);

        LuckyDip luckyDip = luckyDipLookupService.getLuckyDipOrThrow(luckyDipId);
        validateRegistrationWindow(luckyDip);

        String aadhaarHash = AadhaarHashUtil.hashAadhaar(request.getAadhaarId(), luckyDipProperties.getAadhaarSalt());
        UserIdentity user = userIdentityRepository.findByAadhaarHash(aadhaarHash)
                .map(existing -> updateUser(existing, request))
                .orElseGet(() -> createUser(request, aadhaarHash));

        boolean ineligibleDueToRecentWin = eligibilityService
                .getRegistrationIneligibleUserIds(luckyDipId)
                .contains(user.getId());

        Optional<LuckyDipEntry> existingEntry = luckyDipEntryRepository.findByLuckyDipIdAndUserId(
                luckyDipId, user.getId());

        if (existingEntry.isPresent()) {
            LuckyDipEntry entry = existingEntry.get();
            log.info("Duplicate registration detected for luckyDipId={}, userId={}, entryId={}",
                    luckyDipId, user.getId(), entry.getId());
            return RegistrationResult.builder()
                    .duplicate(true)
                    .ineligibleDueToRecentWin(ineligibleDueToRecentWin)
                    .response(buildResponse(luckyDipId, user.getId(), entry))
                    .build();
        }
        EntryStatus entryStatus = ineligibleDueToRecentWin ? EntryStatus.INELIGIBLE : EntryStatus.REGISTERED;
        LuckyDipEntry entry = LuckyDipEntry.builder()
                .luckyDip(luckyDip)
                .user(user)
                .status(entryStatus)
                .build();
        entry = luckyDipEntryRepository.save(entry);


        if (ineligibleDueToRecentWin) {
            log.info("User marked INELIGIBLE for luckyDipId={}, userId={}, entryId={}",
                    luckyDipId, user.getId(), entry.getId());
        } else {
            log.info("User registered for luckyDipId={}, userId={}, entryId={}",
                    luckyDipId, user.getId(), entry.getId());
        }

        return RegistrationResult.builder()
                .duplicate(false)
                .ineligibleDueToRecentWin(ineligibleDueToRecentWin)
                .response(buildResponse(luckyDipId, user.getId(), entry))
                .build();
    }

    private RegisterUserResponse buildResponse(Long luckyDipId, Long userId, LuckyDipEntry entry) {
        return RegisterUserResponse.builder()
                .luckyDipId(luckyDipId)
                .userId(userId)
                .entryId(entry.getId())
                .entryStatus(entry.getStatus())
                .build();
    }

    private void validateRegistrationWindow(LuckyDip luckyDip) {
        if (luckyDip.getStatus() != LuckyDipStatus.OPEN) {
            throw new BusinessException("Lottery is not open for registration");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(luckyDip.getStartTime()) || now.isAfter(luckyDip.getEndTime())) {
            throw new BusinessException("Invalid registration time for this lottery");
        }
    }

    private UserIdentity createUser(RegisterUserRequest request, String aadhaarHash) {
        UserIdentity user = UserIdentity.builder()
                .aadhaarHash(aadhaarHash)
                .name(request.getName())
                .email(request.getEmail())
                .mobile(request.getMobile())
                .age(request.getAge())
                .professionType(request.getProfessionType())
                .salaryRange(request.getSalaryRange())
                .build();
        user = userIdentityRepository.save(user);
        log.info("User created with userId={}", user.getId());
        return user;
    }

    private UserIdentity updateUser(UserIdentity user, RegisterUserRequest request) {
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setMobile(request.getMobile());
        user.setAge(request.getAge());
        user.setProfessionType(request.getProfessionType());
        user.setSalaryRange(request.getSalaryRange());
        user = userIdentityRepository.save(user);
        log.info("User updated with userId={}", user.getId());
        return user;
    }

    @Data
    @Builder
    public static class RegistrationResult {
        private RegisterUserResponse response;
        private boolean duplicate;
        private boolean ineligibleDueToRecentWin;
    }
}
