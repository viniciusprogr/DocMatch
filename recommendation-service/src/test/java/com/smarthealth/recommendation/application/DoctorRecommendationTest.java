package com.smarthealth.recommendation.application;

import com.smarthealth.recommendation.application.port.PlacesGateway;
import com.smarthealth.recommendation.application.usecase.RecommendEstablishmentsUseCase;
import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.service.DistanceCalculator;
import com.smarthealth.recommendation.domain.service.ScoringService;
import com.smarthealth.recommendation.domain.service.SpecialtyMatcher;
import com.smarthealth.recommendation.domain.valueobject.EstablishmentType;
import com.smarthealth.recommendation.domain.valueobject.GeoPoint;
import com.smarthealth.recommendation.domain.valueobject.RankingRules;
import com.smarthealth.recommendation.domain.valueobject.MedicalSpecialty;
import com.smarthealth.recommendation.domain.valueobject.SearchCriteria;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.smarthealth.recommendation.TestData.ORIGIN;
import static com.smarthealth.recommendation.TestData.establishment;
import static org.assertj.core.api.Assertions.assertThat;

class DoctorRecommendationTest {

    /** Registra qual operação do Maps Service foi usada. */
    private static final class RecordingGateway implements PlacesGateway {
        final List<String> calls = new ArrayList<>();
        final List<Establishment> response;

        RecordingGateway(List<Establishment> response) {
            this.response = response;
        }

        @Override
        public List<Establishment> findNearby(EstablishmentType type, GeoPoint origin, int radiusMeters) {
            calls.add("nearby:" + type);
            return response;
        }

        @Override
        public List<Establishment> searchByText(String q, EstablishmentType type, GeoPoint origin, int radiusMeters) {
            calls.add("text:" + type + ":" + q);
            return response;
        }
    }

    private static RecommendEstablishmentsUseCase useCase(PlacesGateway gateway) {
        return new RecommendEstablishmentsUseCase(gateway, new DistanceCalculator(), new ScoringService(),
                new SpecialtyMatcher(), new RankingRules(5, 0.0));
    }

    @Test
    void specialtySearchUsesTextSearchWithSpecialtyTerm() {
        var gateway = new RecordingGateway(List.of());

        useCase(gateway).execute(new SearchCriteria(EstablishmentType.DOCTOR, MedicalSpecialty.CARDIOLOGY, ORIGIN, 5000));

        assertThat(gateway.calls).containsExactly("text:DOCTOR:cardiologista");
    }

    @Test
    void hospitalWithSpecialtySearchesSpecializedHospitals() {
        var gateway = new RecordingGateway(List.of());

        useCase(gateway).execute(new SearchCriteria(EstablishmentType.HOSPITAL, MedicalSpecialty.PEDIATRICS, ORIGIN, 5000));

        assertThat(gateway.calls).containsExactly("text:HOSPITAL:hospital pediatra");
    }

    @Test
    void doctorWithoutSpecialtyUsesNearbySearch() {
        var gateway = new RecordingGateway(List.of());

        useCase(gateway).execute(new SearchCriteria(EstablishmentType.DOCTOR, null, ORIGIN, 5000));

        assertThat(gateway.calls).containsExactly("nearby:DOCTOR");
    }

    @Test
    void confirmedSpecialtyOutranksEquivalentGenericClinic() {
        var gateway = new RecordingGateway(List.of(
                establishment("g", "Centro Médico Genérico", 1000, 4.6, 100),
                establishment("c", "Clínica de Cardiologia", 1000, 4.6, 100)));

        var result = useCase(gateway)
                .execute(new SearchCriteria(EstablishmentType.DOCTOR, MedicalSpecialty.CARDIOLOGY, ORIGIN, 5000));

        assertThat(result.recommendations()).extracting(r -> r.establishment().id()).containsExactly("c", "g");
        assertThat(result.recommendations().get(0).score().specialty()).isEqualTo(1.0);
        assertThat(result.recommendations().get(1).score().specialty()).isEqualTo(0.5);
    }
}
