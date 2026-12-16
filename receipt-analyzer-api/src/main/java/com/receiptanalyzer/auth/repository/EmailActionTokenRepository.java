package com.receiptanalyzer.auth.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.receiptanalyzer.auth.entity.EmailActionToken;
import com.receiptanalyzer.auth.entity.EmailActionTokenType;
import jakarta.persistence.LockModeType;

public interface EmailActionTokenRepository extends JpaRepository<EmailActionToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select token from EmailActionToken token
            join fetch token.user
            where token.tokenHash = :tokenHash
              and token.type = :type
              and token.consumedAt is null
              and token.expiresAt > :now
            """)
    Optional<EmailActionToken> findUsableTokenForUpdate(
            @Param("tokenHash") String tokenHash,
            @Param("type") EmailActionTokenType type,
            @Param("now") Instant now);

    @Query("""
            select count(token) from EmailActionToken token
            where token.user.id = :userId
              and token.type = :type
              and token.createdAt > :cutoff
              and token.consumedAt is null
              and token.expiresAt > :now
            """)
    long countRecentUsableTokens(
            @Param("userId") Long userId,
            @Param("type") EmailActionTokenType type,
            @Param("cutoff") Instant cutoff,
            @Param("now") Instant now);

    void deleteAllByUser_IdAndType(Long userId, EmailActionTokenType type);
}
