package com.smarthealth.recommendation.infrastructure;

import com.smarthealth.recommendation.domain.service.ScoringService;
import com.smarthealth.recommendation.domain.valueobject.ScoringWeights;
import com.smarthealth.recommendation.infrastructure.config.RecommendationConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.client.RestClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/** Garante que pesos inválidos impedem a subida do serviço e que pesos válidos são aplicados. */
class ScoringConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                    HttpMessageConvertersAutoConfiguration.class, RestClientAutoConfiguration.class))
            .withUserConfiguration(RecommendationConfig.class)
            .withBean(CircuitBreakerRegistry.class, CircuitBreakerRegistry::ofDefaults)
            .withPropertyValues("maps-service.url=http://localhost:1", "recommendation.max-results=5");

    @Test
    void usesSpecWeightsByDefault() {
        runner.run(context -> assertThat(context.getBean(ScoringService.class).weights())
                .isEqualTo(ScoringWeights.SPEC_DEFAULT));
    }

    @Test
    void appliesConfiguredWeights() {
        runner.withPropertyValues(
                        "recommendation.weights.distance=0.25", "recommendation.weights.rating=0.25",
                        "recommendation.weights.relevance=0.25", "recommendation.weights.specialty=0.25")
                .run(context -> assertThat(context.getBean(ScoringService.class).weights())
                        .isEqualTo(new ScoringWeights(0.25, 0.25, 0.25, 0.25)));
    }

    @Test
    void failsToStartWhenWeightsDoNotSumToOne() {
        runner.withPropertyValues(
                        "recommendation.weights.distance=0.9", "recommendation.weights.rating=0.9",
                        "recommendation.weights.relevance=0.0", "recommendation.weights.specialty=0.0")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("somar 1.0"));
    }
}
