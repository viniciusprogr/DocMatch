package com.smarthealth.maps.infrastructure.config;

import com.smarthealth.maps.application.port.PlacesCache;
import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.application.usecase.GetPlaceDetailsUseCase;
import com.smarthealth.maps.application.usecase.SearchPlacesUseCase;
import com.smarthealth.maps.infrastructure.cache.SpringPlacesCache;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfig {

    @Bean
    public PlacesCache placesCache(CacheManager cacheManager, MeterRegistry meterRegistry) {
        return new SpringPlacesCache(cacheManager, meterRegistry);
    }

    @Bean
    public SearchPlacesUseCase searchPlacesUseCase(PlacesProvider provider, PlacesCache placesCache) {
        return new SearchPlacesUseCase(provider, placesCache);
    }

    @Bean
    public GetPlaceDetailsUseCase getPlaceDetailsUseCase(PlacesProvider provider) {
        return new GetPlaceDetailsUseCase(provider);
    }
}
