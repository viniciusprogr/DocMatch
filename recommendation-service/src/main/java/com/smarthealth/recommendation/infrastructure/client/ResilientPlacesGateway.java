package com.smarthealth.recommendation.infrastructure.client;

import com.smarthealth.recommendation.application.port.MapsUnavailableException;
import com.smarthealth.recommendation.application.port.PlacesGateway;
import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.valueobject.EstablishmentType;
import com.smarthealth.recommendation.domain.valueobject.GeoPoint;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;

import java.util.List;
import java.util.function.Supplier;

/**
 * Circuit Breaker na chamada ao Maps Service, evitando falhas em cascata (seção 5.1).
 * Não há retry aqui: as novas tentativas já acontecem no Maps Service, junto à Google,
 * e repeti-las em cada camada multiplicaria a carga durante uma falha.
 */
public class ResilientPlacesGateway implements PlacesGateway {

    private final PlacesGateway delegate;
    private final CircuitBreaker circuitBreaker;

    public ResilientPlacesGateway(PlacesGateway delegate, CircuitBreaker circuitBreaker) {
        this.delegate = delegate;
        this.circuitBreaker = circuitBreaker;
    }

    @Override
    public List<Establishment> findNearby(EstablishmentType type, GeoPoint origin, int radiusMeters) {
        return execute(() -> delegate.findNearby(type, origin, radiusMeters));
    }

    @Override
    public List<Establishment> searchByText(String textQuery, EstablishmentType type, GeoPoint origin, int radiusMeters) {
        return execute(() -> delegate.searchByText(textQuery, type, origin, radiusMeters));
    }

    private <T> T execute(Supplier<T> call) {
        try {
            return circuitBreaker.executeSupplier(call);
        } catch (CallNotPermittedException e) {
            throw new MapsUnavailableException("Circuit breaker aberto para o Maps Service", e);
        }
    }
}
