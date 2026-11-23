package com.smarthealth.ai.infrastructure.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.smarthealth.ai.application.port.UserProfileGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.OptionalInt;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

/** Cliente do User Service (preferências e histórico), com falhas toleradas. */
public class UserServiceClient implements UserProfileGateway {

    private static final Logger log = LoggerFactory.getLogger(UserServiceClient.class);

    private final RestClient restClient;
    private final Executor executor;

    public UserServiceClient(RestClient restClient, Executor executor) {
        this.restClient = restClient;
        this.executor = executor;
    }

    @Override
    public OptionalInt preferredRadiusMeters(String userId) {
        if (userId == null || userId.isBlank()) {
            return OptionalInt.empty();
        }
        try {
            PreferencesResponse preferences = restClient.get()
                    .uri("/internal/v1/users/{id}/preferences", userId)
                    .retrieve()
                    .body(PreferencesResponse.class);
            return preferences == null || preferences.searchRadiusMeters() == null
                    ? OptionalInt.empty()
                    : OptionalInt.of(preferences.searchRadiusMeters());
        } catch (RestClientException e) {
            log.warn("Não foi possível obter as preferências do usuário; usando o raio padrão: {}", e.getMessage());
            return OptionalInt.empty();
        }
    }

    @Override
    public void recordHistory(HistoryRecord record) {
        try {
            executor.execute(() -> send(record));
        } catch (RejectedExecutionException e) {
            log.warn("Histórico não registrado (executor indisponível)");
        }
    }

    private void send(HistoryRecord record) {
        try {
            restClient.post()
                    .uri("/internal/v1/history")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(record)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Falha ao registrar histórico no User Service: {}", e.getMessage());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PreferencesResponse(String favoriteSpecialty, Integer searchRadiusMeters) {
    }
}
