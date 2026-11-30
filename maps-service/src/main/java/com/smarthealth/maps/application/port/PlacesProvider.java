package com.smarthealth.maps.application.port;

import com.smarthealth.maps.domain.entity.Place;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;

import java.util.List;
import java.util.Optional;

/**
 * Porta para o fornecedor de mapas (Especificação 2.3 - Maps Service).
 * Trocar Google Maps por Mapbox/OpenStreetMap significa apenas criar outra implementação.
 */
public interface PlacesProvider {

    /** Nearby Search: estabelecimentos de uma categoria dentro da área. */
    List<Place> nearbySearch(PlaceCategory category, SearchArea area);

    /** Text Search: busca textual (ex.: "cardiologista") priorizando a área. */
    List<Place> textSearch(String textQuery, PlaceCategory category, SearchArea area);

    /** Place Details: endereço, avaliação, telefone e horário de funcionamento. */
    Optional<Place> placeDetails(String placeId);
}
