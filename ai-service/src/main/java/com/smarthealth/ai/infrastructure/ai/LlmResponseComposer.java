package com.smarthealth.ai.infrastructure.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.application.port.ResponseComposer;
import com.smarthealth.ai.domain.entity.SearchIntent;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/**
 * Redige a resposta final com o LLM a partir do ranking já calculado pelo backend.
 * Se o LLM falhar, ou se a resposta não citar a principal recomendação, usa o template determinístico.
 */
public class LlmResponseComposer implements ResponseComposer {

    private static final Logger log = LoggerFactory.getLogger(LlmResponseComposer.class);

    private final ResponseSynthesisAssistant assistant;
    private final ResponseComposer fallback;
    private final ObjectMapper objectMapper;
    private final Timer latency;

    public LlmResponseComposer(ResponseSynthesisAssistant assistant, ResponseComposer fallback,
                               ObjectMapper objectMapper, MeterRegistry meterRegistry) {
        this.assistant = assistant;
        this.fallback = fallback;
        this.objectMapper = objectMapper;
        this.latency = Timer.builder("ai_latency")
                .description("Latência das chamadas ao LLM")
                .tag("operation", "response_synthesis")
                .register(meterRegistry);
    }

    @Override
    public String compose(String query, SearchIntent intent, RankingResult result) {
        if (result.places().isEmpty()) {
            return fallback.compose(query, intent, result);
        }
        try {
            String text = latency.record(() -> assistant.synthesize(query, toJson(result)));
            String topName = result.places().getFirst().name();
            if (text == null || text.isBlank() || !text.contains(topName)) {
                log.warn("Resposta do LLM descartada por não citar a principal recomendação");
                return fallback.compose(query, intent, result);
            }
            return text.trim();
        } catch (RuntimeException e) {
            log.warn("Falha no LLM ao redigir a resposta, usando template: {}", e.getMessage());
            return fallback.compose(query, intent, result);
        }
    }

    private String toJson(RankingResult result) {
        List<Map<String, Object>> items = result.places().stream()
                .map(p -> Map.<String, Object>of(
                        "rank", p.rank(),
                        "nome", p.name(),
                        "distanciaKm", Math.round(p.distanceMeters() / 100.0) / 10.0,
                        "avaliacao", p.rating() == null ? "sem avaliações" : p.rating()))
                .toList();
        try {
            return objectMapper.writeValueAsString(items);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
