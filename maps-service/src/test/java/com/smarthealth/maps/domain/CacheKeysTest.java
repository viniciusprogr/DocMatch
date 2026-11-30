package com.smarthealth.maps.domain;

import com.smarthealth.maps.domain.service.CacheKeys;
import com.smarthealth.maps.domain.valueobject.GeoPoint;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CacheKeysTest {

    private static final SearchArea AREA = new SearchArea(new GeoPoint(-23.55052, -46.63331), 5000);

    @Test
    void nearbyKeyFollowsSpecFormat() {
        // Formato da seção 5.2: hospital:{latitude_arredondada}:{longitude_arredondada}:{raio}
        assertThat(CacheKeys.nearby(PlaceCategory.HOSPITAL, AREA)).isEqualTo("hospital:-23.551:-46.633:5000");
    }

    @Test
    void textKeyNormalizesQuery() {
        assertThat(CacheKeys.text("  Psicólogo  Infantil ", PlaceCategory.DOCTOR, AREA))
                .isEqualTo("text:doctor:psicologo-infantil:-23.551:-46.633:5000");
    }
}
