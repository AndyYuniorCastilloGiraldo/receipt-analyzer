SET @receiptly_email_verified_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND column_name = 'email_verified'
);

SET @receiptly_email_verified_ddl = IF(
    @receiptly_email_verified_exists = 0,
    'ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE',
    'SELECT 1'
);

PREPARE receiptly_email_verified_statement FROM @receiptly_email_verified_ddl;
EXECUTE receiptly_email_verified_statement;
DEALLOCATE PREPARE receiptly_email_verified_statement;

CREATE TABLE IF NOT EXISTS email_action_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    token_hash VARCHAR(64) NOT NULL,
    type VARCHAR(32) NOT NULL,
    user_id BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    consumed_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_email_action_token_hash UNIQUE (token_hash),
    INDEX idx_email_action_user_type_created (user_id, type, created_at),
    INDEX idx_email_action_expiry (expires_at),
    CONSTRAINT fk_email_action_token_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
