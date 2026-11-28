package com.receiptanalyzer.config;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Configuration
@ConditionalOnProperty(name = "app.security.jwt.enabled", havingValue = "true")
public class JwtConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(JwtConfig.class);
    private static final int JWT_KEY_LENGTH_BYTES = 32;

    @Bean
    @Profile("local")
    public SecretKey jwtSecretKey(@Value("${JWT_SECRET:}") String secret) {
        if (secret.isBlank()) {
            byte[] generatedKey = new byte[JWT_KEY_LENGTH_BYTES];
            new SecureRandom().nextBytes(generatedKey);
            LOGGER.warn("No JWT_SECRET configured in local profile; using a temporary key. "
                    + "Tokens will be invalid after restarting the application.");
            return new SecretKeySpec(generatedKey, "HmacSHA256");
        }
        return createSecretKey(secret);
    }

    @Bean
    @Profile("!local")
    public SecretKey jwtSecretKeyForNonLocalProfile(@Value("${JWT_SECRET:}") String secret) {
        return createSecretKey(secret);
    }

    private SecretKey createSecretKey(String secret) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < JWT_KEY_LENGTH_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must be set to at least 32 UTF-8 bytes when JWT is enabled.");
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }
}
