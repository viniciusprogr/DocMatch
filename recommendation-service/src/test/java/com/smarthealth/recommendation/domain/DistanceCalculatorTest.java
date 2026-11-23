package com.smarthealth.recommendation.domain;

import com.smarthealth.recommendation.domain.service.DistanceCalculator;
import com.smarthealth.recommendation.domain.valueobject.GeoPoint;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class DistanceCalculatorTest {

    private final DistanceCalculator calculator = new DistanceCalculator();

    @Test
    void samePointIsZero() {
        GeoPoint p = new GeoPoint(-23.5505, -46.6333);
        assertThat(calculator.distanceMeters(p, p)).isZero();
    }

    @Test
    void saoPauloToRioIsAbout361Km() {
        GeoPoint saoPaulo = new GeoPoint(-23.5505, -46.6333);
        GeoPoint rio = new GeoPoint(-22.9068, -43.1729);

        assertThat(calculator.distanceMeters(saoPaulo, rio)).isCloseTo(360_750, within(1_000.0));
    }

    @Test
    void oneThousandthDegreeOfLatitudeIsAbout111Meters() {
        GeoPoint a = new GeoPoint(-23.5505, -46.6333);
        GeoPoint b = new GeoPoint(-23.5515, -46.6333);

        assertThat(calculator.distanceMeters(a, b)).isCloseTo(111.2, within(0.5));
    }
}
