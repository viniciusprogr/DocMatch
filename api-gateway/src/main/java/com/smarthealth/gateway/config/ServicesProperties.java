package com.smarthealth.gateway.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "services")
public record ServicesProperties(
        @NotBlank String aiServiceUrl,
        @NotBlank String userServiceUrl
) {
}
