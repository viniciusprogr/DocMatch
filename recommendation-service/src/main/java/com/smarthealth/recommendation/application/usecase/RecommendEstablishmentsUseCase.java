package com.smarthealth.recommendation.application.usecase;

import com.smarthealth.recommendation.application.port.PlacesGateway;
import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.entity.RankedEstablishment;
import com.smarthealth.recommendation.domain.service.DistanceCalculator;
import com.smarthealth.recommendation.domain.service.ScoringService;
import com.smarthealth.recommendation.domain.valueobject.SearchCriteria;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pipeline de recomendação (passos 7 a 11 do fluxo da seção 3):
 * busca os dados brutos, calcula distâncias, aplica filtros, calcula o score e ordena.
 */
public class RecommendEstablishmentsUseCase {

    private final PlacesGateway placesGateway;
    private final DistanceCalculator distanceCalculator;
    private final ScoringService scoringService;
    private final int maxResults;

    public RecommendEstablishmentsUseCase(PlacesGateway placesGateway, DistanceCalculator distanceCalculator,
                                          ScoringService scoringService, int maxResults) {
        this.placesGateway = placesGateway;
        this.distanceCalculator = distanceCalculator;
        this.scoringService = scoringService;
        this.maxResults = maxResults;
    }

    public RecommendationResult execute(SearchCriteria criteria) {
        List<Establishment> candidates = deduplicate(
                placesGateway.findNearby(criteria.type(), criteria.origin(), criteria.radiusMeters()));

        record Candidate(Establishment establishment, double distanceMeters) {
        }
        List<Candidate> eligible = candidates.stream()
                .filter(e -> e.location() != null && !e.isPermanentlyClosed())
                .map(e -> new Candidate(e, distanceCalculator.distanceMeters(criteria.origin(), e.location())))
                .filter(c -> c.distanceMeters() <= criteria.radiusMeters())
                .toList();

        int maxRatingCount = eligible.stream()
                .map(c -> c.establishment().userRatingCount())
                .filter(n -> n != null)
                .max(Integer::compare)
                .orElse(0);

        List<RankedEstablishment> ranked = eligible.stream()
                .map(c -> new RankedEstablishment(c.establishment(), c.distanceMeters(),
                        scoringService.score(c.establishment(), c.distanceMeters(), criteria.radiusMeters(), maxRatingCount, 1.0)))
                .sorted(Comparator.comparingDouble((RankedEstablishment r) -> r.score().total()).reversed()
                        .thenComparingDouble(RankedEstablishment::distanceMeters))
                .limit(maxResults)
                .toList();

        return new RecommendationResult(ranked, eligible.size());
    }

    private static List<Establishment> deduplicate(List<Establishment> establishments) {
        Map<String, Establishment> byId = new LinkedHashMap<>();
        establishments.forEach(e -> byId.putIfAbsent(e.id(), e));
        return List.copyOf(byId.values());
    }

    /**
     * @param totalEligible quantos locais passaram pelos filtros, antes do corte em {@code maxResults}
     */
    public record RecommendationResult(List<RankedEstablishment> recommendations, int totalEligible) {
    }
}
