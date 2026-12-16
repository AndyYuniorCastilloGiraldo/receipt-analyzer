package com.receiptanalyzer.ai.service;

import java.time.LocalDate;
import java.time.ZoneId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.receiptanalyzer.ai.entity.AiDailyUsage;
import com.receiptanalyzer.ai.repository.AiDailyUsageRepository;
import com.receiptanalyzer.shared.exception.BusinessException;
import com.receiptanalyzer.shared.exception.ResourceNotFoundException;
import com.receiptanalyzer.shared.util.EmailNormalizer;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.repository.UserRepository;
import org.springframework.http.HttpStatus;

@Service
public class AiUsageService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiUsageService.class);
    private static final ZoneId QUOTA_ZONE = ZoneId.of("America/Lima");

    private final UserRepository userRepository;
    private final AiDailyUsageRepository usageRepository;
    private final int dailyQuota;

    public AiUsageService(
            UserRepository userRepository,
            AiDailyUsageRepository usageRepository,
            @Value("${app.ai.daily-quota-per-user:20}") int dailyQuota) {
        if (dailyQuota < 1) {
            throw new IllegalArgumentException("The daily AI quota must be greater than zero.");
        }
        this.userRepository = userRepository;
        this.usageRepository = usageRepository;
        this.dailyQuota = dailyQuota;
    }

    @Transactional
    public void consumeDailyRequest(String email) {
        User user = userRepository.findByEmailIgnoreCaseForUpdate(EmailNormalizer.normalize(email))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        LocalDate today = LocalDate.now(QUOTA_ZONE);
        AiDailyUsage usage = usageRepository.findByUser_IdAndUsageDate(user.getId(), today)
                .orElseGet(() -> new AiDailyUsage(user, today));

        if (usage.getRequestCount() >= dailyQuota) {
            LOGGER.info("receipt.analysis.quota.completed outcome=rejected quota_period=daily");
            throw new BusinessException(
                    "Alcanzaste el límite diario de análisis. Intenta de nuevo mañana.",
                    HttpStatus.TOO_MANY_REQUESTS);
        }

        usage.setRequestCount(usage.getRequestCount() + 1);
        usageRepository.save(usage);
        LOGGER.info("receipt.analysis.quota.completed outcome=allowed quota_period=daily");
    }
}
