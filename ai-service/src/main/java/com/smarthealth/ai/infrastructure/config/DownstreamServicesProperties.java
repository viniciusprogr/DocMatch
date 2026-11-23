package com.smarthealth.ai.infrastructure.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Endereços e tempos limite dos serviços chamados pelo AI Service. */
@Validated
@ConfigurationProperties(prefix = "services")
public record DownstreamServicesProperties(
        @Valid @NotNull Endpoint recommendationService,
        @Valid @NotNull Endpoint userService
) {

    public record Endpoint(@NotBlank String url, Duration connectTimeout, Duration readTimeout) {
        public Endpoint {
            if (connectTimeout == null) {
                connectTimeout = Duration.ofSeconds(1);
            }
            if (readTimeout == null) {
                readTimeout = Duration.ofSeconds(10);
            }
        }
    }
}
