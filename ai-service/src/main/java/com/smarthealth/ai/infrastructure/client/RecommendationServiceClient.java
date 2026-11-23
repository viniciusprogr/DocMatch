package com.smarthealth.ai.infrastructure.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.smarthealth.ai.application.port.RankingGateway;
import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.application.port.RankingResult.RankedPlace;
import com.smarthealth.ai.application.port.RankingUnavailableException;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/** Cliente HTTP do Recommendation Service. */
public class RecommendationServiceClient implements RankingGateway {

    private final RestClient restClient;

    public RecommendationServiceClient(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public RankingResult rank(SearchIntent intent) {
        var request = new RankingRequest(intent.type(), intent.specialty(), intent.location().latitude(),
                intent.location().longitude(), intent.radiusMeters());
        try {
            RankingResponse response = restClient.post()
                    .uri("/api/v1/rankings")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(RankingResponse.class);
            if (response == null) {
                return new RankingResult(List.of(), 0);
            }
            return new RankingResult(response.recommendations(), response.totalFound());
        } catch (RestClientException e) {
            throw new RankingUnavailableException("Falha ao consultar o Recommendation Service: " + e.getMessage(), e);
        }
    }

    record RankingRequest(EstablishmentType type, MedicalSpecialty specialty, double latitude, double longitude,
                          int radiusMeters) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RankingResponse(List<RankedPlace> recommendations, int totalFound) {
    }
}
