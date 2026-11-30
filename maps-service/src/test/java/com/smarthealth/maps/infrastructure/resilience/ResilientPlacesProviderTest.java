package com.smarthealth.maps.infrastructure.resilience;

import com.smarthealth.maps.application.port.MapsProviderException;
import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.domain.entity.Place;
import com.smarthealth.maps.domain.valueobject.GeoPoint;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResilientPlacesProviderTest {

    private static final SearchArea AREA = new SearchArea(new GeoPoint(-23.5505, -46.6333), 5000);

    /** Mesmas regras do application.yml, com espera mínima para o teste ser rápido. */
    private static Retry retry() {
        return Retry.of("test", RetryConfig.custom()
                .maxAttempts(3)
                .waitDuration(Duration.ofMillis(1))
                .retryOnException(new TransientFailurePredicate())
                .build());
    }

    private static CircuitBreaker circuitBreaker() {
        return CircuitBreaker.of("test", CircuitBreakerConfig.custom()
                .slidingWindowSize(4)
                .minimumNumberOfCalls(4)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofMinutes(1))
                .recordExceptions(MapsProviderException.class)
                .build());
    }

    private static PlacesProvider failingWith(AtomicInteger calls, Supplier<RuntimeException> error) {
        return new PlacesProvider() {
            @Override
            public List<Place> nearbySearch(PlaceCategory category, SearchArea area) {
                calls.incrementAndGet();
                throw error.get();
            }

            @Override
            public List<Place> textSearch(String textQuery, PlaceCategory category, SearchArea area) {
                return nearbySearch(category, area);
            }

            @Override
            public Optional<Place> placeDetails(String placeId) {
                return Optional.empty();
            }
        };
    }

    @Test
    void retriesTransientFailuresUpToTwoTimes() {
        AtomicInteger calls = new AtomicInteger();
        var provider = new ResilientPlacesProvider(
                failingWith(calls, () -> new MapsProviderException("503", null, true)), circuitBreaker(), retry());

        assertThatThrownBy(() -> provider.nearbySearch(PlaceCategory.HOSPITAL, AREA)).isInstanceOf(MapsProviderException.class);
        assertThat(calls).hasValue(3);
    }

    @Test
    void doesNotRetryClientErrors() {
        AtomicInteger calls = new AtomicInteger();
        var provider = new ResilientPlacesProvider(
                failingWith(calls, () -> new MapsProviderException("400", null, false)), circuitBreaker(), retry());

        assertThatThrownBy(() -> provider.nearbySearch(PlaceCategory.HOSPITAL, AREA)).isInstanceOf(MapsProviderException.class);
        assertThat(calls).hasValue(1);
    }

    @Test
    void openCircuitStopsCallingTheProvider() {
        AtomicInteger calls = new AtomicInteger();
        CircuitBreaker circuitBreaker = circuitBreaker();
        var provider = new ResilientPlacesProvider(
                failingWith(calls, () -> new MapsProviderException("400", null, false)), circuitBreaker, retry());

        for (int i = 0; i < 4; i++) {
            assertThatThrownBy(() -> provider.nearbySearch(PlaceCategory.HOSPITAL, AREA));
        }
        assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        assertThatThrownBy(() -> provider.nearbySearch(PlaceCategory.HOSPITAL, AREA))
                .isInstanceOf(MapsProviderException.class)
                .hasMessageContaining("Circuit breaker aberto");
        assertThat(calls).hasValue(4);
    }
}
