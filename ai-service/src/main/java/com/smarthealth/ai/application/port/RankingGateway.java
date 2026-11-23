package com.smarthealth.ai.application.port;

import com.smarthealth.ai.domain.entity.SearchIntent;

/** Porta para o Recommendation Service (passo 6 do fluxo da seção 3). */
public interface RankingGateway {

    RankingResult rank(SearchIntent intent);
}
