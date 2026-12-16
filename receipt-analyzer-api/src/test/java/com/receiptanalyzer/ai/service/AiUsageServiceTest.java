package com.receiptanalyzer.ai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.receiptanalyzer.ai.entity.AiDailyUsage;
import com.receiptanalyzer.ai.repository.AiDailyUsageRepository;
import com.receiptanalyzer.shared.exception.BusinessException;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.repository.UserRepository;

class AiUsageServiceTest {

    private static final String EMAIL = "owner@example.com";
    private static final Long USER_ID = 17L;

    private UserRepository userRepository;
    private AiDailyUsageRepository usageRepository;
    private AiUsageService usageService;
    private User user;

    @BeforeEach
    void setUp() {
        userRepository = org.mockito.Mockito.mock(UserRepository.class);
        usageRepository = org.mockito.Mockito.mock(AiDailyUsageRepository.class);
        usageService = new AiUsageService(userRepository, usageRepository, 2);
        user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);
        when(userRepository.findByEmailIgnoreCaseForUpdate(EMAIL)).thenReturn(Optional.of(user));
    }

    @Test
    void countsValidatedRequestsAgainstDailyQuota() {
        LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
        AiDailyUsage usage = new AiDailyUsage(user, today);
        usage.setRequestCount(1);
        when(usageRepository.findByUser_IdAndUsageDate(USER_ID, today)).thenReturn(Optional.of(usage));

        usageService.consumeDailyRequest(EMAIL);

        assertEquals(2, usage.getRequestCount());
        verify(usageRepository).save(usage);
    }

    @Test
    void rejectsRequestsOnceDailyQuotaIsReached() {
        LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
        AiDailyUsage usage = new AiDailyUsage(user, today);
        usage.setRequestCount(2);
        when(usageRepository.findByUser_IdAndUsageDate(USER_ID, today)).thenReturn(Optional.of(usage));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> usageService.consumeDailyRequest(EMAIL));

        assertEquals(429, exception.getStatus().value());
        assertEquals(2, usage.getRequestCount());
        verify(usageRepository, never()).save(any());
    }
}
