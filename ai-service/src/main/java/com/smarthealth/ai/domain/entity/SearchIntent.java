package com.smarthealth.ai.domain.entity;

import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.GeoLocation;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;

import java.util.Objects;

/**
 * Intenção estruturada extraída do texto do usuário (Especificação 2.3 - Output Estruturado).
 *
 * @param specialty pode ser nulo (ex.: busca por hospital sem especialidade)
 * @param type      nulo apenas quando {@code status} é diferente de SEARCH
 */
public record SearchIntent(
        IntentStatus status,
        EstablishmentType type,
        MedicalSpecialty specialty,
        GeoLocation location,
        int radiusMeters
) {

    public SearchIntent {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(location, "location");
        if (status == IntentStatus.SEARCH && type == null) {
            throw new IllegalArgumentException("Uma intenção de busca precisa de um tipo");
        }
    }

    public static SearchIntent search(EstablishmentType type, MedicalSpecialty specialty, GeoLocation location, int radiusMeters) {
        return new SearchIntent(IntentStatus.SEARCH, type, specialty, location, radiusMeters);
    }

    public static SearchIntent emergency(GeoLocation location, int radiusMeters) {
        return new SearchIntent(IntentStatus.EMERGENCY, null, null, location, radiusMeters);
    }

    public static SearchIntent needsClarification(GeoLocation location, int radiusMeters) {
        return new SearchIntent(IntentStatus.NEEDS_CLARIFICATION, null, null, location, radiusMeters);
    }

    public boolean isSearch() {
        return status == IntentStatus.SEARCH;
    }
}
