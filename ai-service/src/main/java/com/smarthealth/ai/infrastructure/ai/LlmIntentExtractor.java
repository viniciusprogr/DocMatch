package com.smarthealth.ai.infrastructure.ai;

import com.smarthealth.ai.application.port.ExtractedIntent;
import com.smarthealth.ai.application.port.IntentExtractor;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Extrator de intenção via LLM (LangChain4j). Mede a latência na métrica {@code ai_latency}. */
public class LlmIntentExtractor implements IntentExtractor {

    private static final String SPECIALTY_CODES = Arrays.stream(MedicalSpecialty.values())
            .map(Enum::name)
            .collect(Collectors.joining(", "));

    private final IntentExtractionAssistant assistant;
    private final Timer latency;

    public LlmIntentExtractor(IntentExtractionAssistant assistant, MeterRegistry meterRegistry) {
        this.assistant = assistant;
        this.latency = Timer.builder("ai_latency")
                .description("Latência das chamadas ao LLM")
                .tag("operation", "intent_extraction")
                .register(meterRegistry);
    }

    @Override
    public ExtractedIntent extract(String query) {
        LlmIntentPayload payload = latency.record(() -> assistant.extract(query, SPECIALTY_CODES));
        if (payload == null) {
            return ExtractedIntent.empty();
        }
        return new ExtractedIntent(
                parseType(payload.type()),
                MedicalSpecialty.fromCode(payload.specialty()).orElse(null),
                payload.radiusMeters(),
                Boolean.TRUE.equals(payload.emergency()));
    }

    private static EstablishmentType parseType(String value) {
        if (value == null) {
            return null;
        }
        return Arrays.stream(EstablishmentType.values())
                .filter(t -> t.name().equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElse(null);
    }
}
