package com.smarthealth.maps.infrastructure.resilience;

import com.smarthealth.maps.application.port.MapsProviderException;
import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.domain.entity.Place;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Decorador de resiliência do fornecedor de mapas (Especificação 5.1):
 * Retry (falhas transitórias) envolvendo um Circuit Breaker. Cada tentativa conta para o
 * Circuit Breaker; com o circuito aberto, as chamadas falham imediatamente sem acionar a Google.
 * O tempo limite de 2s é aplicado pelo próprio cliente HTTP.
 */
public class ResilientPlacesProvider implements PlacesProvider {

    private final PlacesProvider delegate;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public ResilientPlacesProvider(PlacesProvider delegate, CircuitBreaker circuitBreaker, Retry retry) {
        this.delegate = delegate;
        this.circuitBreaker = circuitBreaker;
        this.retry = retry;
    }

    @Override
    public List<Place> nearbySearch(PlaceCategory category, SearchArea area) {
        return execute(() -> delegate.nearbySearch(category, area));
    }

    @Override
    public List<Place> textSearch(String textQuery, PlaceCategory category, SearchArea area) {
        return execute(() -> delegate.textSearch(textQuery, category, area));
    }

    @Override
    public Optional<Place> placeDetails(String placeId) {
        return execute(() -> delegate.placeDetails(placeId));
    }

    private <T> T execute(Supplier<T> call) {
        Supplier<T> decorated = Retry.decorateSupplier(retry, CircuitBreaker.decorateSupplier(circuitBreaker, call));
        try {
            return decorated.get();
        } catch (CallNotPermittedException e) {
            throw new MapsProviderException("Circuit breaker aberto para o fornecedor de mapas", e, false);
        }
    }
}
