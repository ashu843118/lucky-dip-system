package com.assignment.luckydip.service;

import com.assignment.luckydip.config.LuckyDipProperties;
import com.assignment.luckydip.dto.request.RegisterUserRequest;
import com.assignment.luckydip.entity.LuckyDip;
import com.assignment.luckydip.entity.LuckyDipEntry;
import com.assignment.luckydip.entity.UserIdentity;
import com.assignment.luckydip.enums.*;
import com.assignment.luckydip.exception.BusinessException;
import com.assignment.luckydip.repository.LuckyDipEntryRepository;
import com.assignment.luckydip.repository.UserIdentityRepository;
import com.assignment.luckydip.util.AadhaarHashUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private LuckyDipLookupService luckyDipLookupService;
    @Mock
    private UserIdentityRepository userIdentityRepository;
    @Mock
    private LuckyDipEntryRepository luckyDipEntryRepository;
    @Mock
    private LuckyDipProperties luckyDipProperties;
    @Mock
    private EligibilityService eligibilityService;

    @InjectMocks
    private RegistrationService registrationService;

    private RegisterUserRequest request;
    private LuckyDip luckyDip;

    @BeforeEach
    void setUp() {
        request = new RegisterUserRequest();
        request.setAadhaarId("123456789012");
        request.setName("Test User");
        request.setEmail("test@example.com");
        request.setMobile("9876543210");
        request.setAge(25);
        request.setProfessionType(ProfessionType.STUDENT);
        request.setSalaryRange(SalaryRange.LOW);

        luckyDip = LuckyDip.builder()
                .id(1L)
                .name("Dip")
                .startTime(LocalDateTime.now().minusHours(1))
                .endTime(LocalDateTime.now().plusHours(1))
                .status(LuckyDipStatus.OPEN)
                .paymentExpiryMinutes(5)
                .build();

    }

    @Test
    void registrationBeforeStartTimeFails() {
        luckyDip.setStartTime(LocalDateTime.now().plusDays(1));
        luckyDip.setEndTime(LocalDateTime.now().plusDays(2));
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);

        assertThrows(BusinessException.class, () -> registrationService.registerUser(1L, request));
    }

    @Test
    void registrationAfterEndTimeFails() {
        luckyDip.setStartTime(LocalDateTime.now().minusDays(2));
        luckyDip.setEndTime(LocalDateTime.now().minusDays(1));
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);

        assertThrows(BusinessException.class, () -> registrationService.registerUser(1L, request));
    }

    @Test
    void registrationWhenLotteryIsNotOpenFails() {
        luckyDip.setStatus(LuckyDipStatus.SCORING_COMPLETED);
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);

        assertThrows(BusinessException.class, () -> registrationService.registerUser(1L, request));
    }

    @Test
    void duplicateRegistrationDoesNotCreateDuplicateEntry() {
        when(luckyDipProperties.getAadhaarSalt()).thenReturn("test-salt");
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        String hash = AadhaarHashUtil.hashAadhaar("123456789012", "test-salt");
        UserIdentity user = UserIdentity.builder().id(10L).aadhaarHash(hash).build();
        LuckyDipEntry existing = LuckyDipEntry.builder()
                .id(100L).luckyDip(luckyDip).user(user).status(EntryStatus.REGISTERED).build();

        when(userIdentityRepository.findByAadhaarHash(hash)).thenReturn(Optional.of(user));
        when(userIdentityRepository.save(any())).thenReturn(user);
        when(eligibilityService.getRegistrationIneligibleUserIds(1L)).thenReturn(Collections.emptySet());
        when(luckyDipEntryRepository.findByLuckyDipIdAndUserId(1L, 10L)).thenReturn(Optional.of(existing));

        RegistrationService.RegistrationResult result = registrationService.registerUser(1L, request);

        assertTrue(result.isDuplicate());
        assertFalse(result.isIneligibleDueToRecentWin());
        verify(luckyDipEntryRepository, never()).save(any(LuckyDipEntry.class));
    }

    @Test
    void registrationMarksUserIneligibleIfSelectedInLastFiveLuckyDips() {
        when(luckyDipProperties.getAadhaarSalt()).thenReturn("test-salt");
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(userIdentityRepository.findByAadhaarHash(any())).thenReturn(Optional.empty());
        when(luckyDipEntryRepository.findByLuckyDipIdAndUserId(any(), any())).thenReturn(Optional.empty());
        when(userIdentityRepository.save(any())).thenAnswer(inv -> {
            UserIdentity u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(eligibilityService.getRegistrationIneligibleUserIds(1L)).thenReturn(Set.of(10L));

        ArgumentCaptor<LuckyDipEntry> entryCaptor = ArgumentCaptor.forClass(LuckyDipEntry.class);
        when(luckyDipEntryRepository.save(entryCaptor.capture())).thenAnswer(inv -> {
            LuckyDipEntry e = inv.getArgument(0);
            e.setId(100L);
            return e;
        });

        RegistrationService.RegistrationResult result = registrationService.registerUser(1L, request);

        assertFalse(result.isDuplicate());
        assertTrue(result.isIneligibleDueToRecentWin());
        assertEquals(EntryStatus.INELIGIBLE, entryCaptor.getValue().getStatus());
        assertEquals(EntryStatus.INELIGIBLE, result.getResponse().getEntryStatus());
    }

    @Test
    void aadhaarIsHashedAndRawAadhaarIsNotStored() {
        when(luckyDipProperties.getAadhaarSalt()).thenReturn("test-salt");
        when(luckyDipLookupService.getLuckyDipOrThrow(1L)).thenReturn(luckyDip);
        when(userIdentityRepository.findByAadhaarHash(any())).thenReturn(Optional.empty());
        when(luckyDipEntryRepository.findByLuckyDipIdAndUserId(any(), any())).thenReturn(Optional.empty());
        when(eligibilityService.getRegistrationIneligibleUserIds(any())).thenReturn(Collections.emptySet());

        ArgumentCaptor<UserIdentity> userCaptor = ArgumentCaptor.forClass(UserIdentity.class);
        when(userIdentityRepository.save(userCaptor.capture())).thenAnswer(inv -> {
            UserIdentity u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(luckyDipEntryRepository.save(any())).thenAnswer(inv -> {
            LuckyDipEntry e = inv.getArgument(0);
            e.setId(100L);
            return e;
        });

        registrationService.registerUser(1L, request);

        UserIdentity saved = userCaptor.getValue();
        assertNotEquals("123456789012", saved.getAadhaarHash());
        assertEquals(AadhaarHashUtil.hashAadhaar("123456789012", "test-salt"), saved.getAadhaarHash());
    }
}
