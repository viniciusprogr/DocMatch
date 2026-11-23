package com.smarthealth.recommendation.application.dto;

import com.smarthealth.recommendation.application.usecase.RecommendEstablishmentsUseCase.RecommendationResult;
import com.smarthealth.recommendation.domain.entity.RankedEstablishment;
import com.smarthealth.recommendation.domain.valueobject.ScoreBreakdown;
import com.smarthealth.recommendation.domain.valueobject.ScoringWeights;

import java.util.List;
import java.util.stream.IntStream;

public record RecommendationResponse(
        List<Item> recommendations,
        int totalFound,
        ScoringWeights weights
) {

    public record Item(
            int rank,
            String id,
            String name,
            String address,
            double latitude,
            double longitude,
            long distanceMeters,
            Double rating,
            Integer userRatingCount,
            Boolean openNow,
            String phoneNumber,
            String mapsUri,
            double score,
            ScoreBreakdown scoreBreakdown
    ) {
    }

    public static RecommendationResponse from(RecommendationResult result) {
        List<RankedEstablishment> ranked = result.recommendations();
        List<Item> items = IntStream.range(0, ranked.size())
                .mapToObj(i -> toItem(i + 1, ranked.get(i)))
                .toList();
        return new RecommendationResponse(items, result.totalEligible(), result.weights());
    }

    private static Item toItem(int rank, RankedEstablishment r) {
        var e = r.establishment();
        return new Item(rank, e.id(), e.name(), e.address(), e.location().latitude(), e.location().longitude(),
                Math.round(r.distanceMeters()), e.rating(), e.userRatingCount(), e.openNow(), e.phoneNumber(),
                e.mapsUri(), r.score().total(), r.score());
    }
}
