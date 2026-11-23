package com.smarthealth.recommendation.domain.valueobject;

/**
 * Pesos da fórmula de ranking. Devem ser não negativos e somar 1, para que o score
 * permaneça no intervalo [0, 1] e seja comparável entre buscas.
 */
public record ScoringWeights(double distance, double rating, double relevance, double specialty) {

    /** Pesos definidos na seção 2.3 da especificação. */
    public static final ScoringWeights SPEC_DEFAULT = new ScoringWeights(0.40, 0.30, 0.20, 0.10);

    private static final double TOLERANCE = 1e-6;

    public ScoringWeights {
        if (distance < 0 || rating < 0 || relevance < 0 || specialty < 0) {
            throw new IllegalArgumentException("Os pesos do score não podem ser negativos");
        }
        double sum = distance + rating + relevance + specialty;
        if (Math.abs(sum - 1.0) > TOLERANCE) {
            throw new IllegalArgumentException("Os pesos do score devem somar 1.0 (soma atual: " + sum + ")");
        }
    }
}
