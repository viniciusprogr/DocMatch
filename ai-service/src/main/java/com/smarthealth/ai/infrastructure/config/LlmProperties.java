package com.smarthealth.ai.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuração do provedor de LLM acessado via LangChain4j.
 * Qualquer provedor compatível com a API da OpenAI pode ser usado ajustando {@code baseUrl}.
 * A chave nunca é commitada: vem da variável de ambiente LLM_API_KEY (Especificação 5.3).
 */
@Validated
@ConfigurationProperties(prefix = "llm")
public record LlmProperties(
        boolean enabled,
        String apiKey,
        @NotBlank String baseUrl,
        @NotBlank String model,
        double temperature,
        @Positive int maxRetries,
        Duration timeout
) {
    public LlmProperties {
        if (timeout == null) {
            timeout = Duration.ofSeconds(20);
        }
    }

    public boolean isConfigured() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }
}
