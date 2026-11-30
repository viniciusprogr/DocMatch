package com.smarthealth.ai.infrastructure.client;

import com.smarthealth.ai.application.port.RankingGateway;
import com.smarthealth.ai.application.port.RankingUnavailableException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static com.smarthealth.ai.TestFixtures.hospitalIntent;
import static com.smarthealth.ai.TestFixtures.specExampleRanking;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResilientRankingGatewayTest {

    private static CircuitBreaker circuitBreaker() {
        return CircuitBreaker.of("ranking", CircuitBreakerConfig.custom()
                .slidingWindowSize(2).minimumNumberOfCalls(2).failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofMinutes(1)).build());
    }

    @Test
    void passesThroughSuccessfulCalls() {
        var gateway = new ResilientRankingGateway(intent -> specExampleRanking(), circuitBreaker());

        assertThat(gateway.rank(hospitalIntent()).places()).hasSize(3);
    }

    @Test
    void openCircuitFailsFast() {
        AtomicInteger calls = new AtomicInteger();
        RankingGateway failing = intent -> {
            calls.incrementAndGet();
            throw new RankingUnavailableException("down", new RuntimeException());
        };
        var gateway = new ResilientRankingGateway(failing, circuitBreaker());

        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> gateway.rank(hospitalIntent())).isInstanceOf(RankingUnavailableException.class);
        }
        assertThatThrownBy(() -> gateway.rank(hospitalIntent()))
                .isInstanceOf(RankingUnavailableException.class)
                .hasMessageContaining("Circuit breaker aberto");
        assertThat(calls).hasValue(2);
    }
}
