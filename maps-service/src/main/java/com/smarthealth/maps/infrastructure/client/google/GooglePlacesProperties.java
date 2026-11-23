package com.smarthealth.maps.infrastructure.client.google;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuração da Google Places API. A chave vem de GOOGLE_MAPS_API_KEY e nunca é commitada.
 */
@Validated
@ConfigurationProperties(prefix = "google.places")
public record GooglePlacesProperties(
        String apiKey,
        @NotBlank String baseUrl,
        @Min(1) @Max(20) int maxResults,
        @NotBlank String languageCode,
        @NotBlank String regionCode,
        Duration timeout
) {
    public GooglePlacesProperties {
        if (timeout == null) {
            timeout = Duration.ofSeconds(2);
        }
    }
}
