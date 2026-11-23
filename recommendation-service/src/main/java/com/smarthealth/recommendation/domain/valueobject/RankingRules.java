package com.smarthealth.recommendation.domain.valueobject;

/**
 * Regras de corte do ranking.
 *
 * @param maxResults quantidade máxima de itens devolvidos
 * @param minRating  nota mínima (0 desativa). Locais ainda sem avaliação não são excluídos,
 *                   pois a ausência de nota não indica má qualidade.
 */
public record RankingRules(int maxResults, double minRating) {

    public RankingRules {
        if (maxResults < 1) {
            throw new IllegalArgumentException("maxResults deve ser ao menos 1");
        }
        if (minRating < 0 || minRating > 5) {
            throw new IllegalArgumentException("minRating deve estar entre 0 e 5");
        }
    }

    public boolean meetsMinimumRating(Double rating) {
        return minRating <= 0 || rating == null || rating >= minRating;
    }
}
