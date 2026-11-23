package com.smarthealth.maps.domain.entity;

import com.smarthealth.maps.domain.valueobject.GeoPoint;

import java.io.Serializable;
import java.util.List;

/**
 * Estabelecimento de saúde, independente do fornecedor de mapas.
 * Campos opcionais (avaliação, telefone, horário) podem ser nulos.
 */
public record Place(
        String id,
        String name,
        String address,
        GeoPoint location,
        Double rating,
        Integer userRatingCount,
        List<String> types,
        String businessStatus,
        Boolean openNow,
        String phoneNumber,
        List<String> openingHours,
        String websiteUri,
        String mapsUri
) implements Serializable {

    public Place {
        types = types == null ? List.of() : List.copyOf(types);
        openingHours = openingHours == null ? List.of() : List.copyOf(openingHours);
    }
}
