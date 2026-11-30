package com.smarthealth.maps.application.usecase;

import com.smarthealth.maps.application.port.MapsProviderException;
import com.smarthealth.maps.application.port.PlacesCache;
import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.domain.entity.Place;
import com.smarthealth.maps.domain.service.CacheKeys;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Busca estabelecimentos e devolve os dados brutos. Distância, filtros e ranking são
 * responsabilidade do Recommendation Service.
 * <p>
 * Estratégia (seções 5.1 e 5.2): cache recente → fornecedor (com retry/circuit breaker) →
 * em falha, última resposta conhecida marcada como {@code stale} → sem dados, erro amigável.
 */
public class SearchPlacesUseCase {

    private static final Logger log = LoggerFactory.getLogger(SearchPlacesUseCase.class);

    private final PlacesProvider provider;
    private final PlacesCache cache;

    public SearchPlacesUseCase(PlacesProvider provider, PlacesCache cache) {
        this.provider = provider;
        this.cache = cache;
    }

    public PlacesResult nearby(PlaceCategory category, SearchArea area) {
        Objects.requireNonNull(category, "category");
        return cached(CacheKeys.nearby(category, area), () -> provider.nearbySearch(category, area));
    }

    public PlacesResult text(String textQuery, PlaceCategory category, SearchArea area) {
        if (textQuery == null || textQuery.isBlank()) {
            throw new IllegalArgumentException("O termo de busca é obrigatório");
        }
        String query = textQuery.trim();
        return cached(CacheKeys.text(query, category, area), () -> provider.textSearch(query, category, area));
    }

    private PlacesResult cached(String key, Supplier<List<Place>> fetch) {
        Optional<List<Place>> hit = cache.getFresh(key);
        if (hit.isPresent()) {
            return new PlacesResult(hit.get(), false);
        }
        try {
            List<Place> places = fetch.get();
            cache.put(key, places);
            return new PlacesResult(places, false);
        } catch (MapsProviderException e) {
            Optional<List<Place>> stale = cache.getStale(key);
            if (stale.isPresent()) {
                log.warn("Fornecedor de mapas indisponível; devolvendo dados pré-armazenados para {}", key);
                return new PlacesResult(stale.get(), true);
            }
            throw e;
        }
    }

    /**
     * @param stale true quando os dados vêm do armazenamento de contingência (fornecedor indisponível)
     */
    public record PlacesResult(List<Place> places, boolean stale) {
    }
}
