package com.smarthealth.ai.infrastructure.ai;

import com.smarthealth.ai.application.port.ExtractedIntent;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedIntentExtractorTest {

    private final RuleBasedIntentExtractor extractor = new RuleBasedIntentExtractor();

    @Test
    void extractsHospitalRequest() {
        ExtractedIntent intent = extractor.extract("Quero encontrar um hospital próximo de mim.");

        assertThat(intent.type()).isEqualTo(EstablishmentType.HOSPITAL);
        assertThat(intent.specialty()).isNull();
        assertThat(intent.radiusMeters()).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "Quero um cardiologista perto de mim, CARDIOLOGY",
            "Preciso de um PEDIATRA para meu filho, PEDIATRICS",
            "médico ortopedista em Pinheiros, ORTHOPEDICS",
            "psicólogo bem avaliado, PSYCHOLOGY",
            "clínico geral, GENERAL_PRACTICE"
    })
    void extractsSpecialtyAndImpliesDoctor(String query, MedicalSpecialty expected) {
        ExtractedIntent intent = extractor.extract(query);

        assertThat(intent.type()).isEqualTo(EstablishmentType.DOCTOR);
        assertThat(intent.specialty()).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "'hospital num raio de 3 km', 3000",
            "'cardiologista até 2,5km', 2500",
            "'UPA a 800 metros', 800"
    })
    void extractsExplicitRadius(String query, int expectedMeters) {
        assertThat(extractor.extract(query).radiusMeters()).isEqualTo(expectedMeters);
    }

    @Test
    void doesNotMapSymptomsToSpecialty() {
        // Mapear sintoma -> especialidade seria triagem clínica (seção 8).
        ExtractedIntent intent = extractor.extract("estou com palpitações, o que eu faço?");

        assertThat(intent.specialty()).isNull();
        assertThat(intent.type()).isNull();
    }
}
