package com.smarthealth.user.domain.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/** Registro de uma solicitação de recomendação (tabela recommendation_history). */
public record HistoryEntry(
        UUID id,
        UUID userId,
        String requestType,
        String rawQuery,
        BigDecimal latitude,
        BigDecimal longitude,
        OffsetDateTime createdAt
) {

    public HistoryEntry {
        if (requestType == null || requestType.isBlank() || requestType.length() > 20) {
            throw new IllegalArgumentException("requestType deve ter entre 1 e 20 caracteres");
        }
        if (rawQuery == null || rawQuery.isBlank()) {
            throw new IllegalArgumentException("rawQuery é obrigatório");
        }
        Objects.requireNonNull(latitude, "latitude");
        Objects.requireNonNull(longitude, "longitude");
    }
}
