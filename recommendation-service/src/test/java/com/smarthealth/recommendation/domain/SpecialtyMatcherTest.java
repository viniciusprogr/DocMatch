package com.smarthealth.recommendation.domain;

import com.smarthealth.recommendation.domain.service.SpecialtyMatcher;
import com.smarthealth.recommendation.domain.valueobject.MedicalSpecialty;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.smarthealth.recommendation.TestData.establishment;
import static org.assertj.core.api.Assertions.assertThat;

class SpecialtyMatcherTest {

    private final SpecialtyMatcher matcher = new SpecialtyMatcher();

    @Test
    void noRequestedSpecialtyAlwaysMatches() {
        assertThat(matcher.match(establishment("x", "Hospital X", 0, 4.0, 1), null, false)).isEqualTo(1.0);
    }

    @Test
    void nameConfirmsSpecialtyIgnoringAccentsAndCase() {
        assertThat(matcher.match(establishment("x", "CLÍNICA DE CARDIOLOGIA", 0, 4.0, 1), MedicalSpecialty.CARDIOLOGY, true))
                .isEqualTo(1.0);
        assertThat(matcher.match(establishment("x", "Instituto do Coração - Cardiologista", 0, 4.0, 1),
                MedicalSpecialty.CARDIOLOGY, false)).isEqualTo(1.0);
    }

    @Test
    void providerTypeCanConfirmSpecialty() {
        var dentist = establishment("x", "Sorriso Feliz", 0, 4.0, 1, "OPERATIONAL", List.of("dentist", "health"));

        assertThat(matcher.match(dentist, MedicalSpecialty.DENTISTRY, false)).isEqualTo(1.0);
    }

    @Test
    void searchResultWithoutConfirmationScoresHalf() {
        var generic = establishment("x", "Centro Médico Paulista", 0, 4.0, 1);

        assertThat(matcher.match(generic, MedicalSpecialty.CARDIOLOGY, true)).isEqualTo(0.5);
        assertThat(matcher.match(generic, MedicalSpecialty.CARDIOLOGY, false)).isZero();
    }
}
