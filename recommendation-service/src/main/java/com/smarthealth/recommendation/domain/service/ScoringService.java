package com.smarthealth.recommendation.domain.service;

import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.valueobject.ScoreBreakdown;
import com.smarthealth.recommendation.domain.valueobject.ScoringWeights;

import java.util.Objects;

/**
 * Fórmula de ranking da especificação (seção 2.3), com pesos configuráveis:
 * <pre>
 * Score = (Distância × 0.40) + (Avaliação × 0.30) + (Relevância × 0.20) + (Especialidade × 0.10)
 * </pre>
 * Todos os componentes são normalizados para o intervalo [0, 1]:
 * <ul>
 *   <li>Distância: 1 no ponto de origem, 0 na borda do raio.</li>
 *   <li>Avaliação: nota / 5 (sem avaliação = 0).</li>
 *   <li>Relevância: popularidade relativa, log(1 + nº de avaliações) / log(1 + maior nº do conjunto).</li>
 *   <li>Especialidade: ver {@link SpecialtyMatcher}.</li>
 * </ul>
 */
public class ScoringService {

    private static final double MAX_RATING = 5.0;

    private final ScoringWeights weights;

    public ScoringService() {
        this(ScoringWeights.SPEC_DEFAULT);
    }

    public ScoringService(ScoringWeights weights) {
        this.weights = Objects.requireNonNull(weights, "weights");
    }

    public ScoringWeights weights() {
        return weights;
    }

    public ScoreBreakdown score(Establishment establishment, double distanceMeters, int radiusMeters,
                                int maxRatingCountInResults, double specialtyMatch) {
        double distance = clamp(1.0 - distanceMeters / radiusMeters);
        double rating = establishment.rating() == null ? 0.0 : clamp(establishment.rating() / MAX_RATING);
        double relevance = relevance(establishment.userRatingCount(), maxRatingCountInResults);
        double specialty = clamp(specialtyMatch);

        double total = distance * weights.distance()
                + rating * weights.rating()
                + relevance * weights.relevance()
                + specialty * weights.specialty();
        return new ScoreBreakdown(round(distance), round(rating), round(relevance), round(specialty), round(total));
    }

    private static double relevance(Integer ratingCount, int maxRatingCount) {
        if (ratingCount == null || ratingCount <= 0 || maxRatingCount <= 0) {
            return 0.0;
        }
        return clamp(Math.log1p(ratingCount) / Math.log1p(maxRatingCount));
    }

    private static double clamp(double value) {
        return Math.clamp(value, 0.0, 1.0);
    }

    private static double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }
}
