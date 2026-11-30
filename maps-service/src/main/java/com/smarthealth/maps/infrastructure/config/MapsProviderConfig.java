package com.smarthealth.maps.infrastructure.config;

import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesClient;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesProperties;
import com.smarthealth.maps.infrastructure.client.mock.MockPlacesProvider;
import com.smarthealth.maps.infrastructure.resilience.ResilientPlacesProvider;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/** Seleciona o fornecedor de mapas por configuração: {@code maps.provider=google|mock}. */
@Configuration
@EnableConfigurationProperties(GooglePlacesProperties.class)
public class MapsProviderConfig {

    /** Nome da instância de Circuit Breaker / Retry em application.yml. */
    public static final String RESILIENCE_INSTANCE = "googlePlaces";

    private static final Logger log = LoggerFactory.getLogger(MapsProviderConfig.class);

    @Bean
    @ConditionalOnProperty(name = "maps.provider", havingValue = "google", matchIfMissing = true)
    public PlacesProvider googlePlacesProvider(WebClient.Builder builder, GooglePlacesProperties properties,
                                               MeterRegistry meterRegistry, CircuitBreakerRegistry circuitBreakers,
                                               RetryRegistry retries) {
        return new ResilientPlacesProvider(
                new GooglePlacesClient(builder, properties, meterRegistry),
                circuitBreakers.circuitBreaker(RESILIENCE_INSTANCE),
                retries.retry(RESILIENCE_INSTANCE));
    }

    @Bean
    @ConditionalOnProperty(name = "maps.provider", havingValue = "mock")
    public PlacesProvider mockPlacesProvider() {
        log.warn("Maps Service usando dados FICTÍCIOS (maps.provider=mock). Não utilize em produção.");
        return new MockPlacesProvider();
    }
}
