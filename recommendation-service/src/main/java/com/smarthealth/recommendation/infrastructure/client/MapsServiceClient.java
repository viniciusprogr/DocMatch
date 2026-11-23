package com.smarthealth.recommendation.infrastructure.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.smarthealth.recommendation.application.port.MapsUnavailableException;
import com.smarthealth.recommendation.application.port.PlacesGateway;
import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.valueobject.EstablishmentType;
import com.smarthealth.recommendation.domain.valueobject.GeoPoint;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/** Cliente HTTP do Maps Service. */
public class MapsServiceClient implements PlacesGateway {

    private final RestClient restClient;

    public MapsServiceClient(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public List<Establishment> findNearby(EstablishmentType type, GeoPoint origin, int radiusMeters) {
        return call(() -> restClient.get()
                .uri(uri -> uri.path("/api/v1/places/nearby")
                        .queryParam("category", type.name())
                        .queryParam("latitude", origin.latitude())
                        .queryParam("longitude", origin.longitude())
                        .queryParam("radiusMeters", radiusMeters)
                        .build())
                .retrieve()
                .body(PlacesSearchResponse.class));
    }

    @Override
    public List<Establishment> searchByText(String textQuery, EstablishmentType type, GeoPoint origin, int radiusMeters) {
        return call(() -> restClient.get()
                .uri(uri -> uri.path("/api/v1/places/search")
                        .queryParam("query", textQuery)
                        .queryParam("category", type.name())
                        .queryParam("latitude", origin.latitude())
                        .queryParam("longitude", origin.longitude())
                        .queryParam("radiusMeters", radiusMeters)
                        .build())
                .retrieve()
                .body(PlacesSearchResponse.class));
    }

    private static List<Establishment> call(java.util.function.Supplier<PlacesSearchResponse> request) {
        try {
            PlacesSearchResponse response = request.get();
            if (response == null || response.places() == null) {
                return List.of();
            }
            return response.places().stream().map(PlaceDto::toDomain).toList();
        } catch (RestClientException e) {
            throw new MapsUnavailableException("Falha ao consultar o Maps Service: " + e.getMessage(), e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PlacesSearchResponse(List<PlaceDto> places, boolean stale) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PlaceDto(String id, String name, String address, Double latitude, Double longitude, Double rating,
                    Integer userRatingCount, List<String> types, String businessStatus, Boolean openNow,
                    String phoneNumber, String mapsUri) {

        Establishment toDomain() {
            GeoPoint location = latitude == null || longitude == null ? null : new GeoPoint(latitude, longitude);
            return new Establishment(id, name, address, location, rating, userRatingCount, types, businessStatus,
                    openNow, phoneNumber, mapsUri);
        }
    }
}
