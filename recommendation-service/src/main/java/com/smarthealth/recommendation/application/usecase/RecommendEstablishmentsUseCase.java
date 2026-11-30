package com.smarthealth.recommendation.application.usecase;

import com.smarthealth.recommendation.application.port.PlacesGateway;
import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.entity.RankedEstablishment;
import com.smarthealth.recommendation.domain.service.DistanceCalculator;
import com.smarthealth.recommendation.domain.service.ScoringService;
import com.smarthealth.recommendation.domain.service.SpecialtyMatcher;
import com.smarthealth.recommendation.domain.valueobject.EstablishmentType;
import com.smarthealth.recommendation.domain.valueobject.RankingRules;
import com.smarthealth.recommendation.domain.valueobject.ScoringWeights;
import com.smarthealth.recommendation.domain.valueobject.SearchCriteria;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pipeline de recomendação (passos 7 a 11 do fluxo da seção 3):
 * busca os dados brutos, calcula distâncias, aplica filtros, calcula o score e ordena.
 * <p>
 * Estratégia de busca:
 * <ul>
 *   <li>Sem especialidade: Nearby Search pela categoria (hospital ou médico).</li>
 *   <li>Com especialidade: Text Search pelo termo da especialidade (ex.: "cardiologista"),
 *       que traz apenas locais relacionados a ela.</li>
 * </ul>
 */
public class RecommendEstablishmentsUseCase {

    private final PlacesGateway placesGateway;
    private final DistanceCalculator distanceCalculator;
    private final ScoringService scoringService;
    private final SpecialtyMatcher specialtyMatcher;
    private final RankingRules rules;

    public RecommendEstablishmentsUseCase(PlacesGateway placesGateway, DistanceCalculator distanceCalculator,
                                          ScoringService scoringService, SpecialtyMatcher specialtyMatcher, RankingRules rules) {
        this.placesGateway = placesGateway;
        this.distanceCalculator = distanceCalculator;
        this.scoringService = scoringService;
        this.specialtyMatcher = specialtyMatcher;
        this.rules = rules;
    }

    public RecommendationResult execute(SearchCriteria criteria) {
        boolean bySpecialty = criteria.specialty() != null;
        List<Establishment> candidates = deduplicate(fetchCandidates(criteria));

        record Candidate(Establishment establishment, double distanceMeters) {
        }
        List<Candidate> eligible = candidates.stream()
                .filter(e -> e.location() != null && !e.isPermanentlyClosed())
                .filter(e -> rules.meetsMinimumRating(e.rating()))
                .map(e -> new Candidate(e, distanceCalculator.distanceMeters(criteria.origin(), e.location())))
                .filter(c -> c.distanceMeters() <= criteria.radiusMeters())
                .toList();

        int maxRatingCount = eligible.stream()
                .map(c -> c.establishment().userRatingCount())
                .filter(Objects::nonNull)
                .max(Integer::compare)
                .orElse(0);

        List<RankedEstablishment> ranked = eligible.stream()
                .map(c -> new RankedEstablishment(c.establishment(), c.distanceMeters(),
                        scoringService.score(c.establishment(), c.distanceMeters(), criteria.radiusMeters(), maxRatingCount,
                                specialtyMatcher.match(c.establishment(), criteria.specialty(), bySpecialty))))
                .sorted(Comparator.comparingDouble((RankedEstablishment r) -> r.score().total()).reversed()
                        .thenComparingDouble(RankedEstablishment::distanceMeters))
                .limit(rules.maxResults())
                .toList();

        return new RecommendationResult(ranked, eligible.size(), scoringService.weights());
    }

    private List<Establishment> fetchCandidates(SearchCriteria criteria) {
        if (criteria.specialty() == null) {
            return placesGateway.findNearby(criteria.type(), criteria.origin(), criteria.radiusMeters());
        }
        String term = criteria.type() == EstablishmentType.HOSPITAL
                ? "hospital " + criteria.specialty().searchTerm()
                : criteria.specialty().searchTerm();
        return placesGateway.searchByText(term, criteria.type(), criteria.origin(), criteria.radiusMeters());
    }

    private static List<Establishment> deduplicate(List<Establishment> establishments) {
        Map<String, Establishment> byId = new LinkedHashMap<>();
        establishments.forEach(e -> byId.putIfAbsent(e.id(), e));
        return List.copyOf(byId.values());
    }

    /**
     * @param totalEligible quantos locais passaram pelos filtros, antes do corte em {@code maxResults}
     */
    public record RecommendationResult(List<RankedEstablishment> recommendations, int totalEligible,
                                       ScoringWeights weights) {
    }
}
