package com.smarthealth.gateway;

import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;

import static com.smarthealth.gateway.GatewaySecurityTest.validToken;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RateLimitTest {

    static final MockWebServer BACKEND = new MockWebServer();

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws IOException {
        BACKEND.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                return new MockResponse().setBody("{}").setHeader("Content-Type", "application/json");
            }
        });
        BACKEND.start();
        String url = BACKEND.url("/").toString();
        registry.add("services.ai-service-url", () -> url);
        registry.add("services.user-service-url", () -> url);
        registry.add("gateway.rate-limit.capacity", () -> "3");
        registry.add("gateway.rate-limit.refill-period", () -> "1h");
    }

    @AfterAll
    static void stop() throws IOException {
        BACKEND.shutdown();
    }

    @Autowired
    private WebTestClient client;

    @Test
    void limitsEachUserIndependently() throws Exception {
        String alice = "Bearer " + validToken("alice");
        String bob = "Bearer " + validToken("bob");

        for (int i = 0; i < 3; i++) {
            client.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, alice).exchange().expectStatus().isOk();
        }
        client.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, alice)
                .exchange()
                .expectStatus().isEqualTo(429)
                .expectHeader().exists("Retry-After")
                .expectHeader().valueEquals("X-RateLimit-Remaining", "0");

        client.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, bob).exchange().expectStatus().isOk();
    }
}
