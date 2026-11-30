package com.smarthealth.ai.domain.entity;

public enum IntentStatus {
    /** Pedido de busca válido: segue para o Recommendation Service. */
    SEARCH,
    /** Risco de vida detectado: fluxo normal interrompido e orientação de emergência exibida (seção 8). */
    EMERGENCY,
    /** Não foi possível identificar hospital nem especialidade: o usuário precisa reformular. */
    NEEDS_CLARIFICATION
}
