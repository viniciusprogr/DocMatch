package com.smarthealth.maps.application;

import com.smarthealth.maps.application.port.MapsProviderException;
import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.application.usecase.SearchPlacesUseCase;
import com.smarthealth.maps.application.usecase.SearchPlacesUseCase.PlacesResult;
import com.smarthealth.maps.domain.entity.Place;
import com.smarthealth.maps.domain.valueobject.GeoPoint;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;
import com.smarthealth.maps.infrastructure.cache.SpringPlacesCache;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchPlacesUseCaseTest {

    private static final SearchArea AREA = new SearchArea(new GeoPoint(-23.5505, -46.6333), 5000);
    private static final Place HOSPITAL = new Place("h1", "Hospital A", "Rua 1", new GeoPoint(-23.55, -46.63), 4.7,
            100, List.of("hospital"), "OPERATIONAL", true, null, null, null, null);

    /** Fornecedor controlável: conta chamadas e pode simular indisponibilidade. */
    private static final class FakeProvider implements PlacesProvider {
        final AtomicInteger calls = new AtomicInteger();
        final AtomicBoolean down = new AtomicBoolean();

        @Override
        public List<Place> nearbySearch(PlaceCategory category, SearchArea area) {
            calls.incrementAndGet();
            if (down.get()) {
                throw new MapsProviderException("indisponível", new RuntimeException());
            }
            return List.of(HOSPITAL);
        }

        @Override
        public List<Place> textSearch(String textQuery, PlaceCategory category, SearchArea area) {
            return nearbySearch(category, area);
        }

        @Override
        public Optional<Place> placeDetails(String placeId) {
            return Optional.empty();
        }
    }

    private FakeProvider provider;
    private SimpleMeterRegistry registry;
    private ConcurrentMapCacheManager cacheManager;
    private SearchPlacesUseCase useCase;

    @BeforeEach
    void setUp() {
        provider = new FakeProvider();
        registry = new SimpleMeterRegistry();
        cacheManager = new ConcurrentMapCacheManager(SpringPlacesCache.FRESH, SpringPlacesCache.STALE);
        useCase = new SearchPlacesUseCase(provider, new SpringPlacesCache(cacheManager, registry));
    }

    @Test
    void secondIdenticalQueryIsServedFromCache() {
        useCase.nearby(PlaceCategory.HOSPITAL, AREA);
        PlacesResult second = useCase.nearby(PlaceCategory.HOSPITAL, AREA);

        assertThat(second.places()).containsExactly(HOSPITAL);
        assertThat(second.stale()).isFalse();
        assertThat(provider.calls).hasValue(1);
        assertThat(registry.get("cache_hit").counter().count()).isEqualTo(1);
        assertThat(registry.get("cache_miss").counter().count()).isEqualTo(1);
    }

    @Test
    void nearbyUsersShareCacheEntryThanksToRounding() {
        useCase.nearby(PlaceCategory.HOSPITAL, AREA);
        useCase.nearby(PlaceCategory.HOSPITAL, new SearchArea(new GeoPoint(-23.55052, -46.63328), 5000));

        assertThat(provider.calls).hasValue(1);
    }

    @Test
    void providerOutageFallsBackToStaleData() {
        useCase.nearby(PlaceCategory.HOSPITAL, AREA);
        // Simula a expiração do cache recente (TTL curto); o de contingência (TTL longo) permanece.
        cacheManager.getCache(SpringPlacesCache.FRESH).clear();
        provider.down.set(true);

        PlacesResult result = useCase.nearby(PlaceCategory.HOSPITAL, AREA);

        assertThat(result.stale()).isTrue();
        assertThat(result.places()).containsExactly(HOSPITAL);
    }

    @Test
    void providerOutageWithoutStaleDataPropagatesError() {
        provider.down.set(true);

        assertThatThrownBy(() -> useCase.nearby(PlaceCategory.HOSPITAL, AREA)).isInstanceOf(MapsProviderException.class);
    }

    @Test
    void textSearchRequiresQuery() {
        assertThatThrownBy(() -> useCase.text(" ", PlaceCategory.DOCTOR, AREA)).isInstanceOf(IllegalArgumentException.class);
    }
}
