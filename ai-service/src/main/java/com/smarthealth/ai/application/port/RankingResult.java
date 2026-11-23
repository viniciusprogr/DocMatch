package com.smarthealth.ai.application.port;

import java.util.List;

/** Ranking calculado pelo Recommendation Service. A IA nunca altera a ordem nem os valores. */
public record RankingResult(List<RankedPlace> places, int totalFound) {

    public RankingResult {
        places = places == null ? List.of() : List.copyOf(places);
    }

    public record RankedPlace(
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
            double score
    ) {
    }
}
