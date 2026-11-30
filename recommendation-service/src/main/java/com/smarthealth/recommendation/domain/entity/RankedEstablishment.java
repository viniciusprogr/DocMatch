package com.smarthealth.recommendation.domain.entity;

import com.smarthealth.recommendation.domain.valueobject.ScoreBreakdown;

/** Estabelecimento com distância calculada e score determinístico. */
public record RankedEstablishment(
        Establishment establishment,
        double distanceMeters,
        ScoreBreakdown score
) {
}
