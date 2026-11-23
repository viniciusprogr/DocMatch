package com.smarthealth.maps.infrastructure.client.google;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** Contratos JSON da Google Places API (New) - places.googleapis.com/v1. */
final class GooglePlacesDtos {

    private GooglePlacesDtos() {
    }

    record LatLng(double latitude, double longitude) {
    }

    record Circle(LatLng center, double radius) {
    }

    record CircleArea(Circle circle) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record NearbySearchRequest(
            List<String> includedTypes,
            int maxResultCount,
            String languageCode,
            String regionCode,
            CircleArea locationRestriction
    ) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record TextSearchRequest(
            String textQuery,
            String includedType,
            int pageSize,
            String languageCode,
            String regionCode,
            CircleArea locationBias
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SearchResponse(List<GooglePlace> places) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record LocalizedText(String text, String languageCode) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OpeningHours(Boolean openNow, List<String> weekdayDescriptions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GooglePlace(
            String id,
            LocalizedText displayName,
            String formattedAddress,
            LatLng location,
            Double rating,
            Integer userRatingCount,
            List<String> types,
            String businessStatus,
            String nationalPhoneNumber,
            OpeningHours currentOpeningHours,
            OpeningHours regularOpeningHours,
            String websiteUri,
            String googleMapsUri
    ) {
    }
}
