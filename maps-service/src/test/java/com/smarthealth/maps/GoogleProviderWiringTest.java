package com.smarthealth.maps;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sobe o serviço com o fornecedor Google apontando para um servidor falso e verifica,
 * com a configuração real do application.yml, retry, cache e fallback com dados pré-armazenados.
 */
@SpringBootTest
@AutoConfigureMockMvc
class GoogleProviderWiringTest {

    private static final MockWebServer GOOGLE = new MockWebServer();
    private static final String ONE_HOSPITAL = """
            {"places":[{"id":"h1","displayName":{"text":"Hospital A"},"location":{"latitude":-23.55,"longitude":-46.63},
              "rating":4.7,"userRatingCount":100,"types":["hospital"]}]}
            """;

    @DynamicPropertySource
    static void googleProperties(DynamicPropertyRegistry registry) throws IOException {
        GOOGLE.start();
        registry.add("maps.provider", () -> "google");
        registry.add("google.places.api-key", () -> "test-key");
        registry.add("google.places.base-url", () -> GOOGLE.url("/").toString());
        registry.add("resilience4j.retry.instances.googlePlaces.wait-duration", () -> "1ms");
        registry.add("maps.cache.ttl", () -> "200ms");
    }

    @AfterAll
    static void stop() throws IOException {
        GOOGLE.shutdown();
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void retriesCachesAndFallsBackToStaleData() throws Exception {
        // 1ª consulta: duas falhas transitórias e sucesso na 3ª tentativa.
        GOOGLE.enqueue(new MockResponse().setResponseCode(503));
        GOOGLE.enqueue(new MockResponse().setResponseCode(503));
        GOOGLE.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody(ONE_HOSPITAL));

        search().andExpect(status().isOk())
                .andExpect(jsonPath("$.places[0].name").value("Hospital A"))
                .andExpect(jsonPath("$.stale").value(false));
        assertThat(GOOGLE.getRequestCount()).isEqualTo(3);

        // 2ª consulta idêntica: atendida pelo cache, sem chamar a Google.
        search().andExpect(status().isOk());
        assertThat(GOOGLE.getRequestCount()).isEqualTo(3);

        // Após o TTL do cache recente, a Google falha: devolve os dados pré-armazenados.
        Thread.sleep(300);
        for (int i = 0; i < 3; i++) {
            GOOGLE.enqueue(new MockResponse().setResponseCode(500));
        }
        search().andExpect(status().isOk())
                .andExpect(jsonPath("$.places[0].name").value("Hospital A"))
                .andExpect(jsonPath("$.stale").value(true));
    }

    private org.springframework.test.web.servlet.ResultActions search() throws Exception {
        return mockMvc.perform(get("/api/v1/places/nearby")
                .param("category", "HOSPITAL")
                .param("latitude", "-23.5505")
                .param("longitude", "-46.6333")
                .param("radiusMeters", "5000"));
    }
}
