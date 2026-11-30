package com.smarthealth.user.infrastructure.security;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;

/** Segredo compartilhado com o API Gateway (JWT_SECRET, nunca commitado - seção 5.3). */
@Validated
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(@NotBlank String secret, @NotBlank String issuer, @Min(60) long expirationSeconds) {

    public static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        if (secret != null && !secret.isBlank() && secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("JWT_SECRET deve ter pelo menos " + MIN_SECRET_BYTES + " bytes");
        }
    }
}
