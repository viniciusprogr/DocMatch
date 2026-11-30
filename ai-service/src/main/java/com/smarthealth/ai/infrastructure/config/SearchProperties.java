package com.smarthealth.ai.infrastructure.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Limites do raio de busca (Especificação 1.2 - "raio de busca configurável"). */
@Validated
@ConfigurationProperties(prefix = "search")
public record SearchProperties(
        @Positive int defaultRadiusMeters,
        @Positive int minRadiusMeters,
        @Positive int maxRadiusMeters
) {
    public SearchProperties {
        if (minRadiusMeters > maxRadiusMeters) {
            throw new IllegalArgumentException("search.min-radius-meters não pode ser maior que search.max-radius-meters");
        }
    }
}
