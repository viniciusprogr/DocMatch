package com.smarthealth.user.domain.entity;

import java.util.Objects;
import java.util.UUID;

/**
 * Preferências de busca do usuário.
 *
 * @param favoriteSpecialty código da especialidade (ex.: CARDIOLOGY) ou nulo
 */
public record Preferences(UUID userId, String favoriteSpecialty, int searchRadiusMeters) {

    public static final int DEFAULT_RADIUS_METERS = 5000;
    public static final int MIN_RADIUS_METERS = 100;
    public static final int MAX_RADIUS_METERS = 50000;

    public Preferences {
        Objects.requireNonNull(userId, "userId");
        if (searchRadiusMeters < MIN_RADIUS_METERS || searchRadiusMeters > MAX_RADIUS_METERS) {
            throw new IllegalArgumentException("O raio deve estar entre %d e %d metros".formatted(MIN_RADIUS_METERS, MAX_RADIUS_METERS));
        }
        if (favoriteSpecialty != null) {
            favoriteSpecialty = favoriteSpecialty.isBlank() ? null : favoriteSpecialty.trim().toUpperCase();
        }
    }

    public static Preferences defaults(UUID userId) {
        return new Preferences(userId, null, DEFAULT_RADIUS_METERS);
    }
}
