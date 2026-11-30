package com.smarthealth.ai.infrastructure.client;

import com.smarthealth.ai.application.port.RankingGateway;
import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.application.port.RankingUnavailableException;
import com.smarthealth.ai.domain.entity.SearchIntent;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;

/** Circuit Breaker na chamada ao Recommendation Service, evitando falhas em cascata (seção 5.1). */
public class ResilientRankingGateway implements RankingGateway {

    private final RankingGateway delegate;
    private final CircuitBreaker circuitBreaker;

    public ResilientRankingGateway(RankingGateway delegate, CircuitBreaker circuitBreaker) {
        this.delegate = delegate;
        this.circuitBreaker = circuitBreaker;
    }

    @Override
    public RankingResult rank(SearchIntent intent) {
        try {
            return circuitBreaker.executeSupplier(() -> delegate.rank(intent));
        } catch (CallNotPermittedException e) {
            throw new RankingUnavailableException("Circuit breaker aberto para o Recommendation Service", e);
        }
    }
}
