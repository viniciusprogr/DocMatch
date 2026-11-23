package com.smarthealth.gateway;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** Gateway real com os serviços internos simulados por um MockWebServer. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewaySecurityTest {

    static final String SECRET = "test-secret-with-at-least-32-bytes-0123456789";
    static final String ISSUER = "smart-health-user-service";
    static final MockWebServer BACKEND = new MockWebServer();

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws IOException {
        BACKEND.start();
        String url = BACKEND.url("/").toString();
        registry.add("services.ai-service-url", () -> url);
        registry.add("services.user-service-url", () -> url);
        registry.add("gateway.rate-limit.capacity", () -> "1000");
    }

    @AfterAll
    static void stop() throws IOException {
        BACKEND.shutdown();
    }

    @Autowired
    private WebTestClient client;

    @BeforeEach
    void drainRecordedRequests() throws InterruptedException {
        while (BACKEND.takeRequest(10, TimeUnit.MILLISECONDS) != null) {
            // descarta requisições de testes anteriores
        }
    }

    static String token(String subject, String issuer, String secret, Instant expiresAt) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(subject)
                .issuer(issuer)
                .issueTime(new Date())
                .expirationTime(Date.from(expiresAt))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(secret.getBytes()));
        return jwt.serialize();
    }

    static String validToken(String subject) throws Exception {
        return token(subject, ISSUER, SECRET, Instant.now().plusSeconds(600));
    }

    private static void enqueueOk() {
        BACKEND.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody("{\"ok\":true}"));
    }

    @Test
    void recommendationsRequireAuthentication() throws InterruptedException {
        client.post().uri("/api/v1/recommendations").contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange()
                .expectStatus().isUnauthorized();
        assertThat(BACKEND.takeRequest(200, TimeUnit.MILLISECONDS)).as("nada deve chegar ao serviço interno").isNull();
    }

    @Test
    void validTokenIsForwardedWithUserIdAndSpoofedHeaderIsReplaced() throws Exception {
        enqueueOk();

        client.post().uri("/api/v1/recommendations")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("user-123"))
                .header("X-User-Id", "outro-usuario")
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"query\":\"hospital\"}")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Request-Id")
                .expectHeader().exists("X-RateLimit-Remaining");

        RecordedRequest forwarded = BACKEND.takeRequest(1, TimeUnit.SECONDS);
        assertThat(forwarded.getPath()).isEqualTo("/api/v1/recommendations");
        assertThat(forwarded.getHeaders().values("X-User-Id")).containsExactly("user-123");
        assertThat(forwarded.getHeader("X-Request-Id")).isNotBlank();
    }

    @Test
    void rejectsExpiredWrongIssuerAndBadSignatureTokens() throws Exception {
        String expired = token("u", ISSUER, SECRET, Instant.now().minusSeconds(3600));
        String wrongIssuer = token("u", "atacante", SECRET, Instant.now().plusSeconds(600));
        String wrongSignature = token("u", ISSUER, "another-secret-with-at-least-32-bytes-xyz", Instant.now().plusSeconds(600));

        for (String token : new String[]{expired, wrongIssuer, wrongSignature}) {
            client.get().uri("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .exchange()
                    .expectStatus().isUnauthorized();
        }
    }

    @Test
    void loginAndRegisterArePublic() throws Exception {
        enqueueOk();

        client.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange()
                .expectStatus().isOk();

        RecordedRequest forwarded = BACKEND.takeRequest(1, TimeUnit.SECONDS);
        assertThat(forwarded.getHeader("X-User-Id")).isNull();
    }

    @Test
    void internalEndpointsAreNotRouted() throws Exception {
        client.get().uri("/api/v1/rankings").header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("u"))
                .exchange()
                .expectStatus().isNotFound();
        client.get().uri("/internal/v1/history").header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("u"))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void corsPreflightAllowsConfiguredOrigin() {
        client.options().uri("/api/v1/recommendations")
                .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000");

        client.options().uri("/api/v1/recommendations")
                .header(HttpHeaders.ORIGIN, "http://site-malicioso.com")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void healthIsPublic() {
        client.get().uri("/actuator/health").exchange().expectStatus().isOk();
    }
}
