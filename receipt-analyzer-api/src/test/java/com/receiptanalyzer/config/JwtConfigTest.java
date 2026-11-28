package com.receiptanalyzer.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class JwtConfigTest {

    private final JwtConfig jwtConfig = new JwtConfig();

    @Test
    void localProfileGeneratesAnEphemeralKeyWhenNoSecretIsConfigured() {
        var key = jwtConfig.jwtSecretKey("");

        assertEquals(32, key.getEncoded().length);
        assertEquals("HmacSHA256", key.getAlgorithm());
    }

    @Test
    void providedSecretMustHaveAtLeast32Utf8BytesInLocalProfile() {
        assertThrows(IllegalStateException.class, () -> jwtConfig.jwtSecretKey("too-short"));
    }

    @Test
    void nonLocalProfileRequiresAnExplicitSecret() {
        assertThrows(IllegalStateException.class, () -> jwtConfig.jwtSecretKeyForNonLocalProfile(""));
        assertThrows(
                IllegalStateException.class,
                () -> jwtConfig.jwtSecretKeyForNonLocalProfile("too-short"));
    }
}
