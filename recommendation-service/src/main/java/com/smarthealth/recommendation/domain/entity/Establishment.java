package com.smarthealth.recommendation.domain.entity;

import com.smarthealth.recommendation.domain.valueobject.GeoPoint;

import java.util.List;

/** Estabelecimento bruto vindo do Maps Service, antes de filtros e ranking. */
public record Establishment(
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
        String mapsUri
) {

    public Establishment {
        types = types == null ? List.of() : List.copyOf(types);
    }

    public boolean isPermanentlyClosed() {
        return "CLOSED_PERMANENTLY".equalsIgnoreCase(businessStatus);
    }
}
