package com.smarthealth.maps.infrastructure.client.google;

import com.smarthealth.maps.application.port.MapsProviderException;
import com.smarthealth.maps.domain.entity.Place;
import com.smarthealth.maps.domain.valueobject.GeoPoint;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GooglePlacesClientTest {

    private static final SearchArea AREA = new SearchArea(new GeoPoint(-23.5505, -46.6333), 5000);

    private MockWebServer server;
    private SimpleMeterRegistry registry;
    private GooglePlacesClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        registry = new SimpleMeterRegistry();
        var properties = new GooglePlacesProperties("test-key", server.url("/").toString(), 20, "pt-BR", "BR",
                Duration.ofSeconds(2));
        client = new GooglePlacesClient(WebClient.builder(), properties, registry);
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    private void enqueueJson(String body) {
        server.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody(body));
    }

    @Test
    void nearbySearchSendsSpecCompliantRequestAndMapsPlaces() throws Exception {
        enqueueJson("""
                {"places":[{
                  "id":"abc","displayName":{"text":"Hospital A","languageCode":"pt"},
                  "formattedAddress":"Rua X, 1","location":{"latitude":-23.55,"longitude":-46.63},
                  "rating":4.7,"userRatingCount":1200,"types":["hospital","health"],
                  "businessStatus":"OPERATIONAL","currentOpeningHours":{"openNow":true}
                }]}
                """);

        List<Place> places = client.nearbySearch(PlaceCategory.HOSPITAL, AREA);

        assertThat(places).singleElement().satisfies(p -> {
            assertThat(p.id()).isEqualTo("abc");
            assertThat(p.name()).isEqualTo("Hospital A");
            assertThat(p.rating()).isEqualTo(4.7);
            assertThat(p.userRatingCount()).isEqualTo(1200);
            assertThat(p.openNow()).isTrue();
        });

        RecordedRequest request = server.takeRequest(1, TimeUnit.SECONDS);
        assertThat(request.getPath()).isEqualTo("/v1/places:searchNearby");
        assertThat(request.getHeader("X-Goog-Api-Key")).isEqualTo("test-key");
        assertThat(request.getHeader("X-Goog-FieldMask")).contains("places.rating", "places.location");
        assertThat(request.getBody().readUtf8())
                .contains("\"includedTypes\":[\"hospital\"]")
                .contains("\"radius\":5000.0")
                .contains("\"languageCode\":\"pt-BR\"");
        assertThat(registry.get("google_api_latency").tag("operation", "nearby_search").timer().count()).isEqualTo(1);
    }

    @Test
    void textSearchUsesLocationBias() throws Exception {
        enqueueJson("{}");

        assertThat(client.textSearch("cardiologista", PlaceCategory.DOCTOR, AREA)).isEmpty();

        RecordedRequest request = server.takeRequest(1, TimeUnit.SECONDS);
        assertThat(request.getPath()).isEqualTo("/v1/places:searchText");
        assertThat(request.getBody().readUtf8())
                .contains("\"textQuery\":\"cardiologista\"")
                .contains("\"includedType\":\"doctor\"")
                .contains("\"locationBias\"");
    }

    @Test
    void placeDetailsReturnsPhoneAndOpeningHours() {
        enqueueJson("""
                {"id":"abc","displayName":{"text":"Hospital A"},"location":{"latitude":-23.5,"longitude":-46.6},
                 "nationalPhoneNumber":"(11) 1234-5678",
                 "regularOpeningHours":{"weekdayDescriptions":["segunda-feira: Atendimento 24 horas"]}}
                """);

        Optional<Place> place = client.placeDetails("abc");

        assertThat(place).hasValueSatisfying(p -> {
            assertThat(p.phoneNumber()).isEqualTo("(11) 1234-5678");
            assertThat(p.openingHours()).containsExactly("segunda-feira: Atendimento 24 horas");
        });
    }

    @Test
    void placeDetailsReturnsEmptyOn404() {
        server.enqueue(new MockResponse().setResponseCode(404));

        assertThat(client.placeDetails("missing")).isEmpty();
    }

    @Test
    void httpErrorsBecomeProviderExceptions() {
        server.enqueue(new MockResponse().setResponseCode(503));

        assertThatThrownBy(() -> client.nearbySearch(PlaceCategory.HOSPITAL, AREA))
                .isInstanceOf(MapsProviderException.class)
                .hasMessageContaining("503");
        assertThat(registry.get("google_api_latency").tag("outcome", "error").timer().count()).isEqualTo(1);
    }

    @Test
    void slowResponsesTimeOut() {
        server.enqueue(new MockResponse().setBody("{}").setBodyDelay(4, TimeUnit.SECONDS));

        assertThatThrownBy(() -> client.nearbySearch(PlaceCategory.HOSPITAL, AREA))
                .isInstanceOf(MapsProviderException.class);
    }

    @Test
    void refusesToStartWithoutApiKey() {
        var noKey = new GooglePlacesProperties("", "http://localhost", 20, "pt-BR", "BR", null);

        assertThatThrownBy(() -> new GooglePlacesClient(WebClient.builder(), noKey, registry))
                .isInstanceOf(IllegalStateException.class);
    }
}
