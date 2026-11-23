package com.smarthealth.ai.application.port;

import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;

/**
 * Resultado bruto de um extrator. Campos não identificados ficam nulos e são
 * resolvidos pelas regras de validação do caso de uso.
 */
public record ExtractedIntent(
        EstablishmentType type,
        MedicalSpecialty specialty,
        Integer radiusMeters,
        boolean emergency
) {

    public static ExtractedIntent empty() {
        return new ExtractedIntent(null, null, null, false);
    }
}
