package com.smarthealth.recommendation.infrastructure.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "recommendation")
public record RecommendationProperties(
        @Min(1) @Max(20) int maxResults
) {
}
