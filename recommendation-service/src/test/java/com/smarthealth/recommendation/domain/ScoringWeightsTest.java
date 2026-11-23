package com.smarthealth.recommendation.domain;

import com.smarthealth.recommendation.domain.service.ScoringService;
import com.smarthealth.recommendation.domain.valueobject.RankingRules;
import com.smarthealth.recommendation.domain.valueobject.ScoringWeights;
import org.junit.jupiter.api.Test;

import static com.smarthealth.recommendation.TestData.establishment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScoringWeightsTest {

    @Test
    void specDefaultMatchesDocumentedFormula() {
        assertThat(ScoringWeights.SPEC_DEFAULT).isEqualTo(new ScoringWeights(0.40, 0.30, 0.20, 0.10));
    }

    @Test
    void rejectsWeightsThatDoNotSumToOne() {
        assertThatThrownBy(() -> new ScoringWeights(0.5, 0.3, 0.2, 0.1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("somar 1.0");
    }

    @Test
    void rejectsNegativeWeights() {
        assertThatThrownBy(() -> new ScoringWeights(1.2, -0.2, 0.0, 0.0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void customWeightsChangeTheRanking() {
        var near = establishment("near", "Perto e mal avaliado", 300, 2.0, 50);
        var good = establishment("good", "Longe e bem avaliado", 4000, 5.0, 50);

        var distanceFirst = new ScoringService(new ScoringWeights(0.9, 0.1, 0.0, 0.0));
        var ratingFirst = new ScoringService(new ScoringWeights(0.1, 0.9, 0.0, 0.0));

        assertThat(distanceFirst.score(near, 300, 5000, 50, 1).total())
                .isGreaterThan(distanceFirst.score(good, 4000, 5000, 50, 1).total());
        assertThat(ratingFirst.score(good, 4000, 5000, 50, 1).total())
                .isGreaterThan(ratingFirst.score(near, 300, 5000, 50, 1).total());
    }

    @Test
    void minimumRatingKeepsUnratedPlaces() {
        var rules = new RankingRules(5, 4.0);

        assertThat(rules.meetsMinimumRating(4.2)).isTrue();
        assertThat(rules.meetsMinimumRating(3.9)).isFalse();
        assertThat(rules.meetsMinimumRating(null)).isTrue();
        assertThat(new RankingRules(5, 0).meetsMinimumRating(1.0)).isTrue();
    }
}
