package com.smarthealth.recommendation.domain.valueobject;

import java.util.Objects;

/**
 * Critérios estruturados recebidos do AI Service.
 *
 * @param specialty opcional
 */
public record SearchCriteria(
        EstablishmentType type,
        MedicalSpecialty specialty,
        GeoPoint origin,
        int radiusMeters
) {

    public SearchCriteria {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(origin, "origin");
        if (radiusMeters <= 0) {
            throw new IllegalArgumentException("radiusMeters deve ser positivo");
        }
    }
}
