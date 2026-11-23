package com.smarthealth.ai.application.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.smarthealth.ai.domain.entity.IntentStatus;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;

/** Output estruturado do AI Service, no formato da seção 2.3 da especificação. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StructuredIntentResponse(
        IntentStatus status,
        EstablishmentType type,
        MedicalSpecialty specialty,
        double latitude,
        double longitude,
        int radiusMeters
) {

    public static StructuredIntentResponse from(SearchIntent intent) {
        return new StructuredIntentResponse(
                intent.status(),
                intent.type(),
                intent.specialty(),
                intent.location().latitude(),
                intent.location().longitude(),
                intent.radiusMeters());
    }
}
