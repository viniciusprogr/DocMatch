package com.smarthealth.maps.infrastructure.cache;

import com.smarthealth.maps.application.port.PlacesCache;
import com.smarthealth.maps.domain.entity.Place;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Implementação sobre o Spring Cache (Caffeine ou Redis, conforme {@code spring.cache.type}).
 * Registra as métricas {@code cache_hit} e {@code cache_miss} (seção 5.4).
 * Falhas do próprio cache (ex.: Redis fora do ar) não derrubam a busca: são tratadas como miss.
 */
public class SpringPlacesCache implements PlacesCache {

    public static final String FRESH = "places";
    public static final String STALE = "places-stale";

    private static final Logger log = LoggerFactory.getLogger(SpringPlacesCache.class);

    private final Cache fresh;
    private final Cache stale;
    private final Counter hits;
    private final Counter misses;

    public SpringPlacesCache(CacheManager cacheManager, MeterRegistry meterRegistry) {
        this.fresh = Objects.requireNonNull(cacheManager.getCache(FRESH), "cache " + FRESH);
        this.stale = Objects.requireNonNull(cacheManager.getCache(STALE), "cache " + STALE);
        this.hits = Counter.builder("cache_hit").description("Consultas atendidas pelo cache").tag("cache", FRESH)
                .register(meterRegistry);
        this.misses = Counter.builder("cache_miss").description("Consultas não encontradas no cache").tag("cache", FRESH)
                .register(meterRegistry);
    }

    @Override
    public Optional<List<Place>> getFresh(String key) {
        Optional<List<Place>> value = read(fresh, key);
        (value.isPresent() ? hits : misses).increment();
        return value;
    }

    @Override
    public Optional<List<Place>> getStale(String key) {
        return read(stale, key);
    }

    @Override
    public void put(String key, List<Place> places) {
        // ArrayList é serializável em qualquer backend (Java ou JSON).
        List<Place> value = new ArrayList<>(places);
        try {
            fresh.put(key, value);
            stale.put(key, value);
        } catch (RuntimeException e) {
            log.warn("Não foi possível gravar no cache: {}", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static Optional<List<Place>> read(Cache cache, String key) {
        try {
            return Optional.ofNullable(cache.get(key, List.class)).map(list -> (List<Place>) list);
        } catch (RuntimeException e) {
            log.warn("Falha ao ler o cache {}: {}", cache.getName(), e.getMessage());
            return Optional.empty();
        }
    }
}
