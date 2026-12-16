package com.receiptanalyzer.ai.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.receiptanalyzer.ai.entity.AiDailyUsage;

public interface AiDailyUsageRepository extends JpaRepository<AiDailyUsage, Long> {

    Optional<AiDailyUsage> findByUser_IdAndUsageDate(Long userId, LocalDate usageDate);
}
