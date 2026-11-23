package com.smarthealth.recommendation.application.dto;

import com.smarthealth.recommendation.domain.valueobject.EstablishmentType;
import com.smarthealth.recommendation.domain.valueobject.GeoPoint;
import com.smarthealth.recommendation.domain.valueobject.MedicalSpecialty;
import com.smarthealth.recommendation.domain.valueobject.SearchCriteria;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Solicitação estruturada enviada pelo AI Service (mesmo formato do DTO da seção 2.3). */
public record RecommendationRequest(
        @Schema(example = "DOCTOR") @NotNull EstablishmentType type,
        @Schema(example = "CARDIOLOGY") MedicalSpecialty specialty,
        @Schema(example = "-23.5505") @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @Schema(example = "-46.6333") @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @Schema(example = "5000") @NotNull @Min(100) @Max(50000) Integer radiusMeters
) {

    public SearchCriteria toCriteria() {
        return new SearchCriteria(type, specialty, new GeoPoint(latitude, longitude), radiusMeters);
    }
}
