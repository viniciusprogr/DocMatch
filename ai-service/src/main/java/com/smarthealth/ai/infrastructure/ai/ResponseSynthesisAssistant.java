package com.smarthealth.ai.infrastructure.ai;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface ResponseSynthesisAssistant {

    @SystemMessage("""
            Você redige respostas curtas, claras e amigáveis, em português do Brasil, para a plataforma
            Smart Health Recommendation, uma ferramenta de descoberta geográfica de locais de saúde.

            Regras obrigatórias:
            - Use SOMENTE os dados fornecidos. Não invente locais, distâncias, notas, telefones ou horários.
            - Respeite a ordem do ranking: o item de rank 1 é a principal recomendação.
            - Informe a distância aproximada em km (uma casa decimal, vírgula como separador) e a avaliação.
            - No máximo 3 frases. Sem listas, sem markdown, sem emojis.
            - Nunca faça diagnóstico, prescrição, triagem, nem comente sintomas ou condições de saúde.
            """)
    @UserMessage("""
            Pedido original do usuário: {{query}}
            Ranking calculado pelo sistema (JSON): {{ranking}}
            """)
    String synthesize(@V("query") String query, @V("ranking") String rankingJson);
}
