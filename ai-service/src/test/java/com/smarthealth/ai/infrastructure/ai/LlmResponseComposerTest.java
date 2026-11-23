package com.smarthealth.ai.infrastructure.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static com.smarthealth.ai.TestFixtures.hospitalIntent;
import static com.smarthealth.ai.TestFixtures.specExampleRanking;
import static org.assertj.core.api.Assertions.assertThat;

class LlmResponseComposerTest {

    private static LlmResponseComposer composer(ResponseSynthesisAssistant assistant) {
        return new LlmResponseComposer(assistant, new TemplateResponseComposer(), new ObjectMapper(), new SimpleMeterRegistry());
    }

    @Test
    void usesLlmTextAndSendsOnlyRankingData() {
        AtomicReference<String> sentJson = new AtomicReference<>();
        var composer = composer((query, json) -> {
            sentJson.set(json);
            return "Recomendo o Hospital A, a cerca de 1,2 km, com nota 4,7.";
        });

        String message = composer.compose("hospital perto", hospitalIntent(), specExampleRanking());

        assertThat(message).isEqualTo("Recomendo o Hospital A, a cerca de 1,2 km, com nota 4,7.");
        assertThat(sentJson.get()).contains("\"nome\":\"Hospital A\"", "\"distanciaKm\":1.2");
    }

    @Test
    void fallsBackToTemplateWhenLlmOmitsTopRecommendation() {
        var composer = composer((query, json) -> "O Hospital Inventado é ótimo.");

        assertThat(composer.compose("", hospitalIntent(), specExampleRanking())).startsWith("O Hospital A é a opção mais próxima");
    }

    @Test
    void fallsBackToTemplateWhenLlmFails() {
        var composer = composer((query, json) -> {
            throw new IllegalStateException("timeout");
        });

        assertThat(composer.compose("", hospitalIntent(), specExampleRanking())).startsWith("O Hospital A é a opção mais próxima");
    }
}
