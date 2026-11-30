package com.smarthealth.ai.application.dto;

import com.smarthealth.ai.application.port.RankingResult.RankedPlace;
import com.smarthealth.ai.application.usecase.RecommendUseCase.RecommendationAnswer;
import com.smarthealth.ai.domain.entity.IntentStatus;
import com.smarthealth.ai.domain.service.GovernanceMessages;

import java.util.List;

/** Resposta final devolvida ao frontend (passo 13 do fluxo da seção 3). */
public record RecommendationAnswerResponse(
        IntentStatus status,
        String message,
        StructuredIntentResponse intent,
        List<RankedPlace> recommendations,
        int totalFound,
        String disclaimer
) {

    public static RecommendationAnswerResponse from(RecommendationAnswer answer) {
        return new RecommendationAnswerResponse(
                answer.intent().status(),
                answer.message(),
                StructuredIntentResponse.from(answer.intent()),
                answer.ranking().places(),
                answer.ranking().totalFound(),
                GovernanceMessages.DISCLAIMER);
    }
}
