package com.smarthealth.maps.infrastructure.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.smarthealth.maps.infrastructure.cache.SpringPlacesCache;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.autoconfigure.cache.CacheManagerCustomizer;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Caches do Maps Service com TTL distinto por finalidade:
 * {@code places} (consultas recentes) e {@code places-stale} (contingência).
 * O backend é escolhido por {@code spring.cache.type}: caffeine (local) ou redis (compartilhado).
 */
@Configuration
@EnableCaching
@EnableConfigurationProperties(CacheConfig.PlacesCacheProperties.class)
public class CacheConfig {

    @Bean
    public CacheManagerCustomizer<CaffeineCacheManager> caffeineCustomizer(PlacesCacheProperties properties) {
        return manager -> {
            manager.registerCustomCache(SpringPlacesCache.FRESH, Caffeine.newBuilder()
                    .expireAfterWrite(properties.ttl())
                    .maximumSize(properties.maxEntries())
                    .build());
            manager.registerCustomCache(SpringPlacesCache.STALE, Caffeine.newBuilder()
                    .expireAfterWrite(properties.staleTtl())
                    .maximumSize(properties.maxEntries())
                    .build());
        };
    }

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCustomizer(PlacesCacheProperties properties) {
        return builder -> builder
                .withCacheConfiguration(SpringPlacesCache.FRESH,
                        RedisCacheConfiguration.defaultCacheConfig().entryTtl(properties.ttl()).disableCachingNullValues())
                .withCacheConfiguration(SpringPlacesCache.STALE,
                        RedisCacheConfiguration.defaultCacheConfig().entryTtl(properties.staleTtl()).disableCachingNullValues());
    }

    @Validated
    @ConfigurationProperties(prefix = "maps.cache")
    public record PlacesCacheProperties(Duration ttl, Duration staleTtl, @Positive long maxEntries) {
        public PlacesCacheProperties {
            if (ttl == null) {
                ttl = Duration.ofMinutes(10);
            }
            if (staleTtl == null) {
                staleTtl = Duration.ofHours(24);
            }
        }
    }
}
