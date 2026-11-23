package com.smarthealth.maps.infrastructure.config;

import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.application.usecase.GetPlaceDetailsUseCase;
import com.smarthealth.maps.application.usecase.SearchPlacesUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfig {

    @Bean
    public SearchPlacesUseCase searchPlacesUseCase(PlacesProvider provider) {
        return new SearchPlacesUseCase(provider);
    }

    @Bean
    public GetPlaceDetailsUseCase getPlaceDetailsUseCase(PlacesProvider provider) {
        return new GetPlaceDetailsUseCase(provider);
    }
}
