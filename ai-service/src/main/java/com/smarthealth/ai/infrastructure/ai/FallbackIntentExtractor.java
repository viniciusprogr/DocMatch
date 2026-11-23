package com.smarthealth.ai.infrastructure.ai;

import com.smarthealth.ai.application.port.ExtractedIntent;
import com.smarthealth.ai.application.port.IntentExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Usa o LLM como extrator principal e o extrator por regras como fallback.
 * Campos que o LLM não identificou são completados pelas regras.
 */
public class FallbackIntentExtractor implements IntentExtractor {

    private static final Logger log = LoggerFactory.getLogger(FallbackIntentExtractor.class);

    private final IntentExtractor primary;
    private final IntentExtractor fallback;

    public FallbackIntentExtractor(IntentExtractor primary, IntentExtractor fallback) {
        this.primary = primary;
        this.fallback = fallback;
    }

    @Override
    public ExtractedIntent extract(String query) {
        ExtractedIntent rules = fallback.extract(query);
        try {
            ExtractedIntent llm = primary.extract(query);
            return new ExtractedIntent(
                    llm.type() != null ? llm.type() : rules.type(),
                    llm.specialty() != null ? llm.specialty() : rules.specialty(),
                    llm.radiusMeters() != null ? llm.radiusMeters() : rules.radiusMeters(),
                    llm.emergency() || rules.emergency());
        } catch (RuntimeException e) {
            log.warn("Falha no LLM ao extrair intenção, usando extrator por regras: {}", e.getMessage());
            return rules;
        }
    }
}
