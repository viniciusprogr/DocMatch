package com.smarthealth.maps.domain.valueobject;

import java.util.Objects;

/** Área circular de busca. O limite de 50 km é o máximo aceito pela Google Places API. */
public record SearchArea(GeoPoint center, int radiusMeters) {

    public static final int MAX_RADIUS_METERS = 50_000;

    public SearchArea {
        Objects.requireNonNull(center, "center");
        if (radiusMeters <= 0 || radiusMeters > MAX_RADIUS_METERS) {
            throw new IllegalArgumentException("O raio deve estar entre 1 e " + MAX_RADIUS_METERS + " metros");
        }
    }
}
