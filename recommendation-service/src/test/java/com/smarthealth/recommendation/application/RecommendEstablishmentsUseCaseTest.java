package com.smarthealth.recommendation.application;

import com.smarthealth.recommendation.application.port.PlacesGateway;
import com.smarthealth.recommendation.application.usecase.RecommendEstablishmentsUseCase;
import com.smarthealth.recommendation.application.usecase.RecommendEstablishmentsUseCase.RecommendationResult;
import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.entity.RankedEstablishment;
import com.smarthealth.recommendation.domain.service.DistanceCalculator;
import com.smarthealth.recommendation.domain.service.ScoringService;
import com.smarthealth.recommendation.domain.service.SpecialtyMatcher;
import com.smarthealth.recommendation.domain.valueobject.EstablishmentType;
import com.smarthealth.recommendation.domain.valueobject.GeoPoint;
import com.smarthealth.recommendation.domain.valueobject.RankingRules;
import com.smarthealth.recommendation.domain.valueobject.SearchCriteria;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.smarthealth.recommendation.TestData.ORIGIN;
import static com.smarthealth.recommendation.TestData.establishment;
import static org.assertj.core.api.Assertions.assertThat;

class RecommendEstablishmentsUseCaseTest {

    private static PlacesGateway gatewayReturning(List<Establishment> establishments) {
        return new PlacesGateway() {
            @Override
            public List<Establishment> findNearby(EstablishmentType type, GeoPoint origin, int radiusMeters) {
                return establishments;
            }

            @Override
            public List<Establishment> searchByText(String q, EstablishmentType type, GeoPoint origin, int radiusMeters) {
                return establishments;
            }
        };
    }

    private static RecommendEstablishmentsUseCase useCase(List<Establishment> establishments, int maxResults) {
        return new RecommendEstablishmentsUseCase(gatewayReturning(establishments), new DistanceCalculator(),
                new ScoringService(), new SpecialtyMatcher(), new RankingRules(maxResults, 0.0));
    }

    private static final SearchCriteria HOSPITALS_5KM = new SearchCriteria(EstablishmentType.HOSPITAL, null, ORIGIN, 5000);

    @Test
    void ranksSpecExampleHospitalsInExpectedOrder() {
        var result = useCase(List.of(
                establishment("c", "Hospital C", 4100, 4.5, 800),
                establishment("a", "Hospital A", 1200, 4.7, 800),
                establishment("b", "Hospital B", 2400, 4.8, 800)), 5).execute(HOSPITALS_5KM);

        assertThat(result.recommendations()).extracting(r -> r.establishment().name())
                .containsExactly("Hospital A", "Hospital B", "Hospital C");
        assertThat(result.recommendations().getFirst().distanceMeters()).isCloseTo(1200, org.assertj.core.data.Offset.offset(5.0));
    }

    @Test
    void filtersOutOfRadiusClosedAndLocationlessPlaces() {
        Establishment noLocation = new Establishment("n", "Sem localização", null, null, 5.0, 10, List.of(), "OPERATIONAL",
                null, null, null);
        var result = useCase(List.of(
                establishment("ok", "Dentro do raio", 1000, 4.0, 10),
                establishment("far", "Fora do raio", 7000, 5.0, 10),
                establishment("closed", "Fechado", 500, 5.0, 10, "CLOSED_PERMANENTLY", List.of("hospital")),
                noLocation), 5).execute(HOSPITALS_5KM);

        assertThat(result.recommendations()).extracting(r -> r.establishment().id()).containsExactly("ok");
        assertThat(result.totalEligible()).isEqualTo(1);
    }

    @Test
    void deduplicatesAndLimitsResults() {
        var result = useCase(List.of(
                establishment("1", "A", 100, 4.0, 10),
                establishment("1", "A duplicado", 100, 4.0, 10),
                establishment("2", "B", 200, 4.0, 10),
                establishment("3", "C", 300, 4.0, 10)), 2).execute(HOSPITALS_5KM);

        assertThat(result.recommendations()).hasSize(2);
        assertThat(result.totalEligible()).isEqualTo(3);
        assertThat(result.recommendations()).extracting(RankedEstablishment::establishment)
                .extracting(Establishment::name).doesNotContain("A duplicado");
    }

    @Test
    void minimumRatingFilterIsApplied() {
        var useCase = new RecommendEstablishmentsUseCase(gatewayReturning(List.of(
                establishment("good", "Boa nota", 1000, 4.5, 10),
                establishment("bad", "Nota baixa", 500, 2.0, 10),
                establishment("new", "Sem avaliações", 800, null, null))),
                new DistanceCalculator(), new ScoringService(), new SpecialtyMatcher(), new RankingRules(5, 4.0));

        assertThat(useCase.execute(HOSPITALS_5KM).recommendations())
                .extracting(r -> r.establishment().id())
                .containsExactlyInAnyOrder("good", "new");
    }

    @Test
    void emptyResultsAreHandled() {
        RecommendationResult result = useCase(List.of(), 5).execute(HOSPITALS_5KM);

        assertThat(result.recommendations()).isEmpty();
        assertThat(result.totalEligible()).isZero();
    }
}
