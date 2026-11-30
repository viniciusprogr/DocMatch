package com.smarthealth.recommendation.infrastructure;

import com.smarthealth.recommendation.application.port.MapsUnavailableException;
import com.smarthealth.recommendation.application.port.PlacesGateway;
import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.valueobject.EstablishmentType;
import com.smarthealth.recommendation.domain.valueobject.GeoPoint;
import com.smarthealth.recommendation.infrastructure.client.ResilientPlacesGateway;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.smarthealth.recommendation.TestData.ORIGIN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResilientPlacesGatewayTest {

    @Test
    void openCircuitFailsFastWithoutCallingMapsService() {
        AtomicInteger calls = new AtomicInteger();
        PlacesGateway failing = new PlacesGateway() {
            @Override
            public List<Establishment> findNearby(EstablishmentType type, GeoPoint origin, int radiusMeters) {
                calls.incrementAndGet();
                throw new MapsUnavailableException("down", new RuntimeException());
            }

            @Override
            public List<Establishment> searchByText(String q, EstablishmentType t, GeoPoint o, int r) {
                return findNearby(t, o, r);
            }
        };
        CircuitBreaker circuitBreaker = CircuitBreaker.of("maps", CircuitBreakerConfig.custom()
                .slidingWindowSize(2).minimumNumberOfCalls(2).failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofMinutes(1)).build());
        var gateway = new ResilientPlacesGateway(failing, circuitBreaker);

        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> gateway.findNearby(EstablishmentType.HOSPITAL, ORIGIN, 5000))
                    .isInstanceOf(MapsUnavailableException.class);
        }
        assertThatThrownBy(() -> gateway.findNearby(EstablishmentType.HOSPITAL, ORIGIN, 5000))
                .isInstanceOf(MapsUnavailableException.class)
                .hasMessageContaining("Circuit breaker aberto");
        assertThat(calls).hasValue(2);
    }
}
