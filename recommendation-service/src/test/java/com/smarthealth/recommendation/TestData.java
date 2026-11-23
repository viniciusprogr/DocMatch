package com.smarthealth.recommendation;

import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.valueobject.GeoPoint;

import java.util.List;

public final class TestData {

    public static final GeoPoint ORIGIN = new GeoPoint(-23.5505, -46.6333);
    private static final double METERS_PER_DEGREE_LAT = 111_195.0;

    private TestData() {
    }

    /** Estabelecimento a {@code northMeters} ao norte da origem. */
    public static Establishment establishment(String id, String name, double northMeters, Double rating, Integer ratingCount) {
        return establishment(id, name, northMeters, rating, ratingCount, "OPERATIONAL", List.of("hospital"));
    }

    public static Establishment establishment(String id, String name, double northMeters, Double rating, Integer ratingCount,
                                              String status, List<String> types) {
        GeoPoint location = new GeoPoint(ORIGIN.latitude() + northMeters / METERS_PER_DEGREE_LAT, ORIGIN.longitude());
        return new Establishment(id, name, "Rua " + id, location, rating, ratingCount, types, status, true, null, null);
    }
}
