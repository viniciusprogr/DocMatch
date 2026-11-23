package com.smarthealth.maps.application.usecase;

import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.domain.entity.Place;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;

import java.util.List;
import java.util.Objects;

/**
 * Busca estabelecimentos no fornecedor de mapas e devolve os dados brutos.
 * Distância, filtros e ranking são responsabilidade do Recommendation Service.
 */
public class SearchPlacesUseCase {

    private final PlacesProvider provider;

    public SearchPlacesUseCase(PlacesProvider provider) {
        this.provider = provider;
    }

    public List<Place> nearby(PlaceCategory category, SearchArea area) {
        Objects.requireNonNull(category, "category");
        return provider.nearbySearch(category, area);
    }

    public List<Place> text(String textQuery, PlaceCategory category, SearchArea area) {
        if (textQuery == null || textQuery.isBlank()) {
            throw new IllegalArgumentException("O termo de busca é obrigatório");
        }
        return provider.textSearch(textQuery.trim(), category, area);
    }
}
