package com.smarthealth.maps.domain.service;

import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Chaves de cache no formato da especificação (seção 5.2):
 * {@code hospital:{latitude_arredondada}:{longitude_arredondada}:{raio}}.
 * <p>
 * As coordenadas são arredondadas para 3 casas decimais (~110 m), de modo que
 * usuários muito próximos compartilhem o mesmo resultado em cache.
 */
public final class CacheKeys {

    private CacheKeys() {
    }

    public static String nearby(PlaceCategory category, SearchArea area) {
        return "%s:%s:%s:%d".formatted(category.name().toLowerCase(Locale.ROOT),
                round(area.center().latitude()), round(area.center().longitude()), area.radiusMeters());
    }

    public static String text(String query, PlaceCategory category, SearchArea area) {
        String normalizedQuery = Normalizer.normalize(query, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("\\s+", "-");
        String categoryPart = category == null ? "any" : category.name().toLowerCase(Locale.ROOT);
        return "text:%s:%s:%s:%s:%d".formatted(categoryPart, normalizedQuery,
                round(area.center().latitude()), round(area.center().longitude()), area.radiusMeters());
    }

    static String round(double coordinate) {
        return String.format(Locale.ROOT, "%.3f", coordinate);
    }
}
