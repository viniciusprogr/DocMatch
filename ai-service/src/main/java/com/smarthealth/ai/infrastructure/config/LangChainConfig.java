package com.smarthealth.ai.infrastructure.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração base do LangChain4j.
 * O {@link ChatModel} só é criado quando o LLM está habilitado e com chave configurada;
 * caso contrário o serviço opera apenas com o extrator determinístico.
 */
@Configuration
@EnableConfigurationProperties(LlmProperties.class)
public class LangChainConfig {

    private static final Logger log = LoggerFactory.getLogger(LangChainConfig.class);

    @Bean
    @ConditionalOnExpression("${llm.enabled:false} and '${llm.api-key:}' != ''")
    public ChatModel chatModel(LlmProperties properties) {
        log.info("LLM habilitado: modelo={} baseUrl={}", properties.model(), properties.baseUrl());
        return OpenAiChatModel.builder()
                .apiKey(properties.apiKey())
                .baseUrl(properties.baseUrl())
                .modelName(properties.model())
                .temperature(properties.temperature())
                .timeout(properties.timeout())
                .maxRetries(properties.maxRetries())
                .build();
    }
}
