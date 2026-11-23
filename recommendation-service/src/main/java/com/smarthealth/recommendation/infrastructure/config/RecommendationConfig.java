package com.smarthealth.recommendation.infrastructure.config;

import com.smarthealth.recommendation.application.port.PlacesGateway;
import com.smarthealth.recommendation.application.usecase.RecommendEstablishmentsUseCase;
import com.smarthealth.recommendation.domain.service.DistanceCalculator;
import com.smarthealth.recommendation.domain.service.ScoringService;
import com.smarthealth.recommendation.domain.service.SpecialtyMatcher;
import com.smarthealth.recommendation.domain.valueobject.RankingRules;
import com.smarthealth.recommendation.infrastructure.client.MapsServiceClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@EnableConfigurationProperties({MapsServiceProperties.class, RecommendationProperties.class})
public class RecommendationConfig {

    @Bean
    public PlacesGateway placesGateway(RestClient.Builder builder, MapsServiceProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        return new MapsServiceClient(builder.baseUrl(properties.url()).requestFactory(requestFactory).build());
    }

    @Bean
    public DistanceCalculator distanceCalculator() {
        return new DistanceCalculator();
    }

    @Bean
    public ScoringService scoringService(RecommendationProperties properties) {
        return new ScoringService(properties.weights().toDomain());
    }

    @Bean
    public SpecialtyMatcher specialtyMatcher() {
        return new SpecialtyMatcher();
    }

    @Bean
    public RecommendEstablishmentsUseCase recommendEstablishmentsUseCase(PlacesGateway placesGateway,
                                                                         DistanceCalculator distanceCalculator,
                                                                         ScoringService scoringService,
                                                                         SpecialtyMatcher specialtyMatcher,
                                                                         RecommendationProperties properties) {
        return new RecommendEstablishmentsUseCase(placesGateway, distanceCalculator, scoringService, specialtyMatcher,
                new RankingRules(properties.maxResults(), properties.minRating()));
    }
}
