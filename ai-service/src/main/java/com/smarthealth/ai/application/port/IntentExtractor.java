package com.smarthealth.ai.application.port;

/**
 * Porta de extração de intenção a partir de linguagem natural.
 * Implementações: LLM via LangChain4j e extrator determinístico baseado em regras.
 */
public interface IntentExtractor {

    ExtractedIntent extract(String query);
}
