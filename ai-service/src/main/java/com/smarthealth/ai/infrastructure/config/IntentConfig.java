package com.smarthealth.ai.infrastructure.config;

import com.smarthealth.ai.application.port.IntentExtractor;
import com.smarthealth.ai.application.usecase.ExtractIntentUseCase;
import com.smarthealth.ai.domain.service.EmergencyDetector;
import com.smarthealth.ai.infrastructure.ai.FallbackIntentExtractor;
import com.smarthealth.ai.infrastructure.ai.IntentExtractionAssistant;
import com.smarthealth.ai.infrastructure.ai.LlmIntentExtractor;
import com.smarthealth.ai.infrastructure.ai.RuleBasedIntentExtractor;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(SearchProperties.class)
public class IntentConfig {

    @Bean
    public EmergencyDetector emergencyDetector() {
        return new EmergencyDetector();
    }

    /** LLM como principal quando configurado; extrator por regras sempre disponível como fallback. */
    @Bean
    public IntentExtractor intentExtractor(ObjectProvider<ChatModel> chatModel, MeterRegistry meterRegistry) {
        RuleBasedIntentExtractor rules = new RuleBasedIntentExtractor();
        ChatModel model = chatModel.getIfAvailable();
        if (model == null) {
            return rules;
        }
        IntentExtractionAssistant assistant = AiServices.builder(IntentExtractionAssistant.class)
                .chatModel(model)
                .build();
        return new FallbackIntentExtractor(new LlmIntentExtractor(assistant, meterRegistry), rules);
    }

    @Bean
    public ExtractIntentUseCase extractIntentUseCase(IntentExtractor intentExtractor,
                                                     EmergencyDetector emergencyDetector,
                                                     SearchProperties searchProperties) {
        return new ExtractIntentUseCase(intentExtractor, emergencyDetector, searchProperties);
    }
}
