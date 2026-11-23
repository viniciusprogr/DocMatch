package com.smarthealth.ai.application.usecase;

import com.smarthealth.ai.application.port.RankingGateway;
import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.application.port.ResponseComposer;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.service.GovernanceMessages;
import com.smarthealth.ai.domain.valueobject.GeoLocation;

import java.util.List;

/**
 * Orquestra o fluxo ponta a ponta (seção 3): interpreta o texto, delega o ranking
 * ao Recommendation Service e redige a resposta final.
 */
public class RecommendUseCase {

    private final ExtractIntentUseCase extractIntent;
    private final RankingGateway rankingGateway;
    private final ResponseComposer responseComposer;

    public RecommendUseCase(ExtractIntentUseCase extractIntent, RankingGateway rankingGateway, ResponseComposer responseComposer) {
        this.extractIntent = extractIntent;
        this.rankingGateway = rankingGateway;
        this.responseComposer = responseComposer;
    }

    public RecommendationAnswer execute(String query, GeoLocation location, Integer radiusMeters) {
        SearchIntent intent = extractIntent.execute(query, location, radiusMeters);

        return switch (intent.status()) {
            case EMERGENCY -> new RecommendationAnswer(intent, GovernanceMessages.EMERGENCY, new RankingResult(List.of(), 0));
            case NEEDS_CLARIFICATION ->
                    new RecommendationAnswer(intent, GovernanceMessages.NEEDS_CLARIFICATION, new RankingResult(List.of(), 0));
            case SEARCH -> {
                RankingResult ranking = rankingGateway.rank(intent);
                String message = responseComposer.compose(query, intent, ranking);
                yield new RecommendationAnswer(intent, message, ranking);
            }
        };
    }

    public record RecommendationAnswer(SearchIntent intent, String message, RankingResult ranking) {
    }
}
