package com.smarthealth.ai.infrastructure.ai;

import com.smarthealth.ai.application.port.ExtractedIntent;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.AiServices;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmIntentExtractorTest {

    /** ChatModel falso que devolve sempre o mesmo JSON, simulando o LLM. */
    private static ChatModel fakeModel(String json) {
        return new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                return ChatResponse.builder().aiMessage(AiMessage.from(json)).build();
            }
        };
    }

    private static LlmIntentExtractor extractorUsing(ChatModel model, SimpleMeterRegistry registry) {
        IntentExtractionAssistant assistant = AiServices.builder(IntentExtractionAssistant.class)
                .chatModel(model)
                .build();
        return new LlmIntentExtractor(assistant, registry);
    }

    @Test
    void mapsLlmJsonToStructuredIntentAndRecordsLatency() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        var extractor = extractorUsing(fakeModel(
                "{\"type\":\"DOCTOR\",\"specialty\":\"CARDIOLOGY\",\"radiusMeters\":null,\"emergency\":false}"), registry);

        ExtractedIntent intent = extractor.extract("Quero um cardiologista perto de mim.");

        assertThat(intent.type()).isEqualTo(EstablishmentType.DOCTOR);
        assertThat(intent.specialty()).isEqualTo(MedicalSpecialty.CARDIOLOGY);
        assertThat(intent.radiusMeters()).isNull();
        assertThat(registry.get("ai_latency").timer().count()).isEqualTo(1);
    }

    @Test
    void toleratesUnknownCodes() {
        var extractor = extractorUsing(fakeModel(
                "{\"type\":\"CLINIC\",\"specialty\":\"ASTROLOGY\",\"radiusMeters\":2000,\"emergency\":false}"),
                new SimpleMeterRegistry());

        ExtractedIntent intent = extractor.extract("qualquer coisa");

        assertThat(intent.type()).isNull();
        assertThat(intent.specialty()).isNull();
        assertThat(intent.radiusMeters()).isEqualTo(2000);
    }

    @Test
    void fallbackUsesRulesWhenLlmFails() {
        ChatModel failing = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                throw new IllegalStateException("provedor indisponível");
            }
        };
        var llm = extractorUsing(failing, new SimpleMeterRegistry());
        assertThatThrownBy(() -> llm.extract("hospital")).isInstanceOf(RuntimeException.class);

        var composite = new FallbackIntentExtractor(llm, new RuleBasedIntentExtractor());

        assertThat(composite.extract("hospital perto de mim").type()).isEqualTo(EstablishmentType.HOSPITAL);
    }
}
