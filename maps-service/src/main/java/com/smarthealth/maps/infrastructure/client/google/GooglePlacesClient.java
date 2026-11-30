package com.smarthealth.maps.infrastructure.client.google;

import com.smarthealth.maps.application.port.MapsProviderException;
import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.domain.entity.Place;
import com.smarthealth.maps.domain.valueobject.GeoPoint;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesDtos.Circle;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesDtos.CircleArea;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesDtos.GooglePlace;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesDtos.LatLng;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesDtos.NearbySearchRequest;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesDtos.OpeningHours;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesDtos.SearchResponse;
import com.smarthealth.maps.infrastructure.client.google.GooglePlacesDtos.TextSearchRequest;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Adaptador da Google Places API (New) usando WebClient.
 * Mede a latência de cada chamada na métrica {@code google_api_latency} (seção 5.4).
 */
public class GooglePlacesClient implements PlacesProvider {

    static final String SEARCH_FIELD_MASK = String.join(",",
            "places.id", "places.displayName", "places.formattedAddress", "places.location",
            "places.rating", "places.userRatingCount", "places.types", "places.businessStatus",
            "places.googleMapsUri", "places.currentOpeningHours.openNow");

    static final String DETAILS_FIELD_MASK = String.join(",",
            "id", "displayName", "formattedAddress", "location", "rating", "userRatingCount", "types",
            "businessStatus", "nationalPhoneNumber", "currentOpeningHours.openNow",
            "regularOpeningHours.weekdayDescriptions", "websiteUri", "googleMapsUri");

    private static final String API_KEY_HEADER = "X-Goog-Api-Key";
    private static final String FIELD_MASK_HEADER = "X-Goog-FieldMask";

    private final WebClient webClient;
    private final GooglePlacesProperties properties;
    private final MeterRegistry meterRegistry;

    public GooglePlacesClient(WebClient.Builder builder, GooglePlacesProperties properties, MeterRegistry meterRegistry) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new IllegalStateException("GOOGLE_MAPS_API_KEY não configurada (use MAPS_PROVIDER=mock para desenvolvimento local)");
        }
        this.webClient = builder.baseUrl(properties.baseUrl())
                .defaultHeader(API_KEY_HEADER, properties.apiKey())
                .build();
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    @Override
    public List<Place> nearbySearch(PlaceCategory category, SearchArea area) {
        var request = new NearbySearchRequest(
                List.of(category.providerType()),
                properties.maxResults(),
                properties.languageCode(),
                properties.regionCode(),
                toCircle(area));
        SearchResponse response = timed("nearby_search", () -> webClient.post()
                .uri("/v1/places:searchNearby")
                .contentType(MediaType.APPLICATION_JSON)
                .header(FIELD_MASK_HEADER, SEARCH_FIELD_MASK)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(SearchResponse.class)
                .block(properties.timeout()));
        return toPlaces(response);
    }

    @Override
    public List<Place> textSearch(String textQuery, PlaceCategory category, SearchArea area) {
        var request = new TextSearchRequest(
                textQuery,
                category == null ? null : category.providerType(),
                properties.maxResults(),
                properties.languageCode(),
                properties.regionCode(),
                toCircle(area));
        SearchResponse response = timed("text_search", () -> webClient.post()
                .uri("/v1/places:searchText")
                .contentType(MediaType.APPLICATION_JSON)
                .header(FIELD_MASK_HEADER, SEARCH_FIELD_MASK)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(SearchResponse.class)
                .block(properties.timeout()));
        return toPlaces(response);
    }

    @Override
    public Optional<Place> placeDetails(String placeId) {
        try {
            GooglePlace place = timed("place_details", () -> webClient.get()
                    .uri(uri -> uri.path("/v1/places/{id}")
                            .queryParam("languageCode", properties.languageCode())
                            .queryParam("regionCode", properties.regionCode())
                            .build(placeId))
                    .header(FIELD_MASK_HEADER, DETAILS_FIELD_MASK)
                    .retrieve()
                    .bodyToMono(GooglePlace.class)
                    .block(properties.timeout()));
            return Optional.ofNullable(place).map(GooglePlacesClient::toPlace);
        } catch (MapsProviderException e) {
            if (e.getCause() instanceof WebClientResponseException wcre && wcre.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        }
    }

    private <T> T timed(String operation, Supplier<T> call) {
        Timer.Sample sample = Timer.start(meterRegistry);
        String outcome = "success";
        try {
            return call.get();
        } catch (WebClientResponseException e) {
            outcome = "error";
            boolean transientFailure = e.getStatusCode().is5xxServerError()
                    || e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS;
            throw new MapsProviderException("Google Places respondeu " + e.getStatusCode().value() + " em " + operation,
                    e, transientFailure);
        } catch (RuntimeException e) {
            outcome = "error";
            throw new MapsProviderException("Falha ao chamar a Google Places API em " + operation + ": " + e.getMessage(), e);
        } finally {
            sample.stop(Timer.builder("google_api_latency")
                    .description("Latência das chamadas à Google Places API")
                    .tag("operation", operation)
                    .tag("outcome", outcome)
                    .register(meterRegistry));
        }
    }

    private static CircleArea toCircle(SearchArea area) {
        return new CircleArea(new Circle(
                new LatLng(area.center().latitude(), area.center().longitude()),
                area.radiusMeters()));
    }

    private static List<Place> toPlaces(SearchResponse response) {
        if (response == null || response.places() == null) {
            return List.of();
        }
        return response.places().stream()
                .filter(p -> p.id() != null && p.location() != null)
                .map(GooglePlacesClient::toPlace)
                .toList();
    }

    static Place toPlace(GooglePlace p) {
        OpeningHours current = p.currentOpeningHours();
        OpeningHours regular = p.regularOpeningHours();
        return new Place(
                p.id(),
                p.displayName() == null ? null : p.displayName().text(),
                p.formattedAddress(),
                p.location() == null ? null : new GeoPoint(p.location().latitude(), p.location().longitude()),
                p.rating(),
                p.userRatingCount(),
                p.types(),
                p.businessStatus(),
                current == null ? null : current.openNow(),
                p.nationalPhoneNumber(),
                regular == null ? null : Objects.requireNonNullElse(regular.weekdayDescriptions(), List.of()),
                p.websiteUri(),
                p.googleMapsUri());
    }
}
