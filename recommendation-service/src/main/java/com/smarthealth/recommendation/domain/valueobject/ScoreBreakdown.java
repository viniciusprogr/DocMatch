package com.smarthealth.recommendation.domain.valueobject;

/**
 * Componentes normalizados (0..1) do score e o total ponderado.
 * Expor os componentes torna o ranking auditável e explicável.
 */
public record ScoreBreakdown(
        double distance,
        double rating,
        double relevance,
        double specialty,
        double total
) {
}
