package com.smarthealth.ai.infrastructure.ai;

import dev.langchain4j.model.output.structured.Description;

/** Estrutura JSON devolvida pelo LLM. Os campos são texto para tolerar respostas imprecisas. */
public record LlmIntentPayload(
        @Description("HOSPITAL, DOCTOR ou null") String type,
        @Description("Código da especialidade médica ou null") String specialty,
        @Description("Raio explícito em metros ou null") Integer radiusMeters,
        @Description("true se houver indício de risco de vida") Boolean emergency
) {
}
