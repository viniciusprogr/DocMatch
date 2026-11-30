package com.smarthealth.recommendation.infrastructure.config;

import com.smarthealth.recommendation.domain.valueobject.ScoringWeights;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Regras de negócio configuráveis do ranking.
 *
 * @param maxResults quantidade máxima de estabelecimentos devolvidos
 * @param minRating  nota mínima para entrar no ranking (0 desativa o filtro; locais sem nota são mantidos)
 * @param weights    pesos da fórmula (padrão da especificação: 0.40 / 0.30 / 0.20 / 0.10)
 */
@Validated
@ConfigurationProperties(prefix = "recommendation")
public record RecommendationProperties(
        @Min(1) @Max(20) int maxResults,
        @DecimalMin("0.0") @DecimalMax("5.0") double minRating,
        @Valid Weights weights
) {

    public RecommendationProperties {
        if (weights == null) {
            ScoringWeights d = ScoringWeights.SPEC_DEFAULT;
            weights = new Weights(d.distance(), d.rating(), d.relevance(), d.specialty());
        }
    }

    public record Weights(double distance, double rating, double relevance, double specialty) {

        /** Lança IllegalArgumentException se os pesos forem inválidos, impedindo a subida do serviço. */
        public ScoringWeights toDomain() {
            return new ScoringWeights(distance, rating, relevance, specialty);
        }
    }
}
