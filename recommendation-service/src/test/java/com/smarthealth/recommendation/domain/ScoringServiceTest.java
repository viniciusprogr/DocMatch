package com.smarthealth.recommendation.domain;

import com.smarthealth.recommendation.domain.service.ScoringService;
import com.smarthealth.recommendation.domain.valueobject.ScoreBreakdown;
import org.junit.jupiter.api.Test;

import static com.smarthealth.recommendation.TestData.establishment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ScoringServiceTest {

    private final ScoringService scoring = new ScoringService();

    @Test
    void appliesSpecFormulaWithNormalizedComponents() {
        // Distância 1,2 km em raio de 5 km, nota 4,7, popularidade máxima, especialidade compatível.
        ScoreBreakdown score = scoring.score(establishment("a", "Hospital A", 1200, 4.7, 1000), 1200, 5000, 1000, 1.0);

        assertThat(score.distance()).isEqualTo(0.76);
        assertThat(score.rating()).isEqualTo(0.94);
        assertThat(score.relevance()).isEqualTo(1.0);
        assertThat(score.specialty()).isEqualTo(1.0);
        assertThat(score.total()).isCloseTo(0.76 * 0.40 + 0.94 * 0.30 + 1.0 * 0.20 + 1.0 * 0.10, within(0.001));
    }

    @Test
    void reproducesTheSpecExampleOrdering() {
        // Exemplo da seção 1.3: A (1,2 km | 4,7) > B (2,4 km | 4,8) > C (4,1 km | 4,5)
        double a = scoring.score(establishment("a", "A", 1200, 4.7, 500), 1200, 5000, 500, 1.0).total();
        double b = scoring.score(establishment("b", "B", 2400, 4.8, 500), 2400, 5000, 500, 1.0).total();
        double c = scoring.score(establishment("c", "C", 4100, 4.5, 500), 4100, 5000, 500, 1.0).total();

        assertThat(a).isGreaterThan(b);
        assertThat(b).isGreaterThan(c);
    }

    @Test
    void missingRatingAndReviewsScoreZeroInThoseComponents() {
        ScoreBreakdown score = scoring.score(establishment("x", "X", 0, null, null), 0, 5000, 100, 0.0);

        assertThat(score.rating()).isZero();
        assertThat(score.relevance()).isZero();
        assertThat(score.specialty()).isZero();
        assertThat(score.total()).isEqualTo(0.40);
    }

    @Test
    void distanceComponentIsClampedAtRadiusEdge() {
        assertThat(scoring.score(establishment("x", "X", 6000, 5.0, 1), 6000, 5000, 1, 1.0).distance()).isZero();
    }
}
