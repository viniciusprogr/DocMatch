package com.smarthealth.recommendation.domain.service;

import com.smarthealth.recommendation.domain.valueobject.GeoPoint;

/**
 * Distância em linha reta pela fórmula de Haversine.
 * O cálculo é determinístico e feito no backend, nunca pela IA (Especificação 1.1).
 */
public final class DistanceCalculator {

    /** Raio médio da Terra em metros (IUGG). */
    private static final double EARTH_RADIUS_METERS = 6_371_008.8;

    public double distanceMeters(GeoPoint from, GeoPoint to) {
        double lat1 = Math.toRadians(from.latitude());
        double lat2 = Math.toRadians(to.latitude());
        double deltaLat = lat2 - lat1;
        double deltaLng = Math.toRadians(to.longitude() - from.longitude());

        double a = Math.pow(Math.sin(deltaLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(deltaLng / 2), 2);
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }
}
