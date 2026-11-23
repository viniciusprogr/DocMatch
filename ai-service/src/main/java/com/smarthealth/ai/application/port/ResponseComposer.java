package com.smarthealth.ai.application.port;

import com.smarthealth.ai.domain.entity.SearchIntent;

/** Sintetiza o resultado do ranking em linguagem natural (passo 12 do fluxo da seção 3). */
public interface ResponseComposer {

    /**
     * @param query texto original do usuário (contexto para a redação; não altera os dados do ranking)
     */
    String compose(String query, SearchIntent intent, RankingResult result);
}
