package com.smarthealth.user.interfaces;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthFlowTest {

    private static final String SECRET = "test-secret-with-at-least-32-bytes-0123456789";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private ResultActions register(String name, String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new java.util.LinkedHashMap<>(java.util.Map.of(
                        "name", name, "email", email, "password", password)))));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(java.util.Map.of("email", email, "password", password))));
    }

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    @Test
    void registerLoginAndReadProfile() throws Exception {
        String email = uniqueEmail();

        register("Maria Silva", email.toUpperCase(), "senha-forte-123")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(content().string(not(containsString("senha"))))
                .andExpect(content().string(not(containsString("password"))));

        String body = login(email, "senha-forte-123")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(body).get("accessToken").asText();
        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();
        assertThat(claims.getIssuer()).isEqualTo("smart-health-user-service");
        assertThat(claims.get("name", String.class)).isEqualTo("Maria Silva");

        mockMvc.perform(get("/api/v1/users/me").header("X-User-Id", claims.getSubject()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Maria Silva"))
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void duplicateEmailIsConflict() throws Exception {
        String email = uniqueEmail();
        register("A", email, "senha-forte-123").andExpect(status().isCreated());

        register("B", email.toUpperCase(), "outra-senha-123").andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveSameGenericError() throws Exception {
        String email = uniqueEmail();
        register("A", email, "senha-forte-123").andExpect(status().isCreated());

        JsonNode wrongPassword = objectMapper.readTree(login(email, "errada-123")
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString());
        JsonNode unknownEmail = objectMapper.readTree(login(uniqueEmail(), "errada-123")
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString());

        assertThat(wrongPassword.get("detail")).isEqualTo(unknownEmail.get("detail"));
    }

    @Test
    void validatesRegistration() throws Exception {
        register("A", "nao-e-email", "curta")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void profileWithoutGatewayIdentityIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users/me").header("X-User-Id", "nao-e-uuid")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users/me").header("X-User-Id", UUID.randomUUID().toString()))
                .andExpect(status().isUnauthorized());
    }
}
