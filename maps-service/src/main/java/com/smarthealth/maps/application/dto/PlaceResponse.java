package com.smarthealth.maps.application.dto;

import com.smarthealth.maps.domain.entity.Place;

import java.util.List;

/** Representação REST de um estabelecimento (dados brutos do fornecedor). */
public record PlaceResponse(
        String id,
        String name,
        String address,
        double latitude,
        double longitude,
        Double rating,
        Integer userRatingCount,
        List<String> types,
        String businessStatus,
        Boolean openNow,
        String phoneNumber,
        List<String> openingHours,
        String websiteUri,
        String mapsUri
) {

    public static PlaceResponse from(Place p) {
        return new PlaceResponse(p.id(), p.name(), p.address(), p.location().latitude(), p.location().longitude(),
                p.rating(), p.userRatingCount(), p.types(), p.businessStatus(), p.openNow(), p.phoneNumber(),
                p.openingHours(), p.websiteUri(), p.mapsUri());
    }
}
