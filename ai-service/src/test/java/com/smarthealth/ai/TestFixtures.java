package com.smarthealth.ai;

import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.application.port.RankingResult.RankedPlace;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.GeoLocation;

import java.util.List;

public final class TestFixtures {

    public static final GeoLocation SAO_PAULO = new GeoLocation(-23.5505, -46.6333);

    private TestFixtures() {
    }

    public static RankedPlace place(int rank, String name, long distanceMeters, Double rating, double score) {
        return new RankedPlace(rank, "id-" + rank, name, "Endereço " + rank, -23.55, -46.63, distanceMeters, rating,
                100, true, null, null, score);
    }

    /** Ranking do exemplo da seção 1.3 da especificação. */
    public static RankingResult specExampleRanking() {
        return new RankingResult(List.of(
                place(1, "Hospital A", 1200, 4.7, 0.91),
                place(2, "Hospital B", 2400, 4.8, 0.83),
                place(3, "Hospital C", 4100, 4.5, 0.72)), 3);
    }

    public static SearchIntent hospitalIntent() {
        return SearchIntent.search(EstablishmentType.HOSPITAL, null, SAO_PAULO, 5000);
    }
}
