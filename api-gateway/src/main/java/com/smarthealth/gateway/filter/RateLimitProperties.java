package com.smarthealth.gateway.filter;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Token bucket por cliente: {@code capacity} requisições em rajada, repostas
 * à taxa de {@code capacity} por {@code refillPeriod}.
 */
@Validated
@ConfigurationProperties(prefix = "gateway.rate-limit")
public record RateLimitProperties(boolean enabled, @Positive int capacity, Duration refillPeriod) {

    public RateLimitProperties {
        if (refillPeriod == null) {
            refillPeriod = Duration.ofMinutes(1);
        }
    }
}
