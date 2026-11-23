package com.smarthealth.ai.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Requisição em linguagem natural enviada pelo frontend. */
public record RecommendationQueryRequest(
        @Schema(example = "Quero um cardiologista perto de mim")
        @NotBlank @Size(max = 500) String query,

        @Schema(example = "-23.5505", description = "Localização atual do usuário")
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,

        @Schema(example = "-46.6333")
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,

        @Schema(example = "5000", description = "Opcional. Raio padrão: 5000 m")
        @Min(100) @Max(50000) Integer radiusMeters
) {
}
