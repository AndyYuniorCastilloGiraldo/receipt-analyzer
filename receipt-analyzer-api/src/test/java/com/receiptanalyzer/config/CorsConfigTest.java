package com.receiptanalyzer.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.StandardEnvironment;

class CorsConfigTest {

    private final CorsConfig corsConfig = new CorsConfig();

    @Test
    void productionAllowsExactHttpsOriginsWithoutCredentialedCookies() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.setActiveProfiles("prod");

        var source = corsConfig.corsConfigurationSource("https://receiptly.example", environment);
        var configuration = source.getCorsConfiguration(
                new org.springframework.mock.web.MockHttpServletRequest("GET", "/api/v1/receipts"));

        assertTrue(configuration.getAllowedOrigins().contains("https://receiptly.example"));
        assertFalse(configuration.getAllowCredentials());
        assertTrue(configuration.getAllowedHeaders().contains("Authorization"));
    }

    @Test
    void productionRejectsInsecureWildcardAndPathOrigins() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.setActiveProfiles("prod");

        assertThrows(
                IllegalStateException.class,
                () -> corsConfig.corsConfigurationSource("http://receiptly.example", environment));
        assertThrows(
                IllegalStateException.class,
                () -> corsConfig.corsConfigurationSource("https://*.receiptly.example", environment));
        assertThrows(
                IllegalStateException.class,
                () -> corsConfig.corsConfigurationSource("https://receiptly.example/app", environment));
    }
}
