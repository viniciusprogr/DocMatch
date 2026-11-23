package com.smarthealth.ai.domain.valueobject;

/**
 * Coordenada geográfica informada pelo cliente.
 * "Perto de mim" é interpretado como esta localização: a IA não infere coordenadas.
 */
public record GeoLocation(double latitude, double longitude) {

    public GeoLocation {
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Latitude deve estar entre -90 e 90");
        }
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Longitude deve estar entre -180 e 180");
        }
    }
}
