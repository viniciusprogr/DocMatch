package com.smarthealth.maps.application.usecase;

import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.domain.entity.Place;

import java.util.Optional;

public class GetPlaceDetailsUseCase {

    private final PlacesProvider provider;

    public GetPlaceDetailsUseCase(PlacesProvider provider) {
        this.provider = provider;
    }

    public Optional<Place> execute(String placeId) {
        if (placeId == null || placeId.isBlank()) {
            throw new IllegalArgumentException("placeId é obrigatório");
        }
        return provider.placeDetails(placeId);
    }
}
