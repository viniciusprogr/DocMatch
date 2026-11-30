package com.smarthealth.ai.application.usecase;

import com.smarthealth.ai.application.port.RankingGateway;
import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.application.port.ResponseComposer;
import com.smarthealth.ai.application.port.UserProfileGateway;
import com.smarthealth.ai.application.port.UserProfileGateway.HistoryRecord;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.service.GovernanceMessages;
import com.smarthealth.ai.domain.valueobject.GeoLocation;

import java.util.List;
import java.util.OptionalInt;

/**
 * Orquestra o fluxo ponta a ponta (seção 3): interpreta o texto, delega o ranking
 * ao Recommendation Service, redige a resposta final e registra o histórico.
 */
public class RecommendUseCase {

    private final ExtractIntentUseCase extractIntent;
    private final RankingGateway rankingGateway;
    private final ResponseComposer responseComposer;
    private final UserProfileGateway userProfile;

    public RecommendUseCase(ExtractIntentUseCase extractIntent, RankingGateway rankingGateway,
                            ResponseComposer responseComposer, UserProfileGateway userProfile) {
        this.extractIntent = extractIntent;
        this.rankingGateway = rankingGateway;
        this.responseComposer = responseComposer;
        this.userProfile = userProfile;
    }

    /**
     * @param radiusMeters raio informado na requisição; se nulo, usa a preferência do usuário
     * @param userId       usuário autenticado (cabeçalho X-User-Id do gateway), pode ser nulo
     */
    public RecommendationAnswer execute(String query, GeoLocation location, Integer radiusMeters, String userId) {
        Integer requestedRadius = radiusMeters;
        if (requestedRadius == null && userId != null) {
            OptionalInt preferred = userProfile.preferredRadiusMeters(userId);
            requestedRadius = preferred.isPresent() ? preferred.getAsInt() : null;
        }

        SearchIntent intent = extractIntent.execute(query, location, requestedRadius);
        RecommendationAnswer answer = switch (intent.status()) {
            case EMERGENCY -> new RecommendationAnswer(intent, GovernanceMessages.EMERGENCY, new RankingResult(List.of(), 0));
            case NEEDS_CLARIFICATION ->
                    new RecommendationAnswer(intent, GovernanceMessages.NEEDS_CLARIFICATION, new RankingResult(List.of(), 0));
            case SEARCH -> {
                RankingResult ranking = rankingGateway.rank(intent);
                yield new RecommendationAnswer(intent, responseComposer.compose(query, intent, ranking), ranking);
            }
        };

        userProfile.recordHistory(new HistoryRecord(userId, requestType(intent), query,
                location.latitude(), location.longitude()));
        return answer;
    }

    /** HOSPITAL ou DOCTOR para buscas; EMERGENCY ou NEEDS_CLARIFICATION nos demais casos. */
    private static String requestType(SearchIntent intent) {
        return intent.isSearch() ? intent.type().name() : intent.status().name();
    }

    public record RecommendationAnswer(SearchIntent intent, String message, RankingResult ranking) {
    }
}
