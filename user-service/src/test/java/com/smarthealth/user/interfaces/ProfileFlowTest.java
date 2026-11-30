package com.smarthealth.user.interfaces;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarthealth.user.application.usecase.AuthUseCases;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProfileFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuthUseCases auth;

    @Autowired
    private JdbcTemplate jdbc;

    private String userId;

    @BeforeEach
    void createUser() {
        userId = auth.register("Joana", "joana-" + UUID.randomUUID() + "@example.com", "senha-forte-123").id().toString();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    @Test
    void preferencesDefaultThenUpdate() throws Exception {
        mockMvc.perform(get("/api/v1/users/me/preferences").header("X-User-Id", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchRadiusMeters").value(5000))
                .andExpect(jsonPath("$.favoriteSpecialty").doesNotExist());

        mockMvc.perform(put("/api/v1/users/me/preferences").header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("favoriteSpecialty", "cardiology", "searchRadiusMeters", 3000))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favoriteSpecialty").value("CARDIOLOGY"))
                .andExpect(jsonPath("$.searchRadiusMeters").value(3000));

        // Segunda atualização altera o mesmo registro (um por usuário).
        mockMvc.perform(put("/api/v1/users/me/preferences").header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("searchRadiusMeters", 8000))))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM preferences WHERE user_id = ?", Long.class,
                UUID.fromString(userId))).isEqualTo(1);
        mockMvc.perform(get("/internal/v1/users/{id}/preferences", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchRadiusMeters").value(8000));
    }

    @Test
    void rejectsInvalidRadius() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/preferences").header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("searchRadiusMeters", 999_999))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void historyIsRecordedAndListedNewestFirst() throws Exception {
        for (String query : new String[]{"hospital perto de mim", "cardiologista num raio de 3 km"}) {
            mockMvc.perform(post("/internal/v1/history").contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("userId", userId, "requestType", query.startsWith("hospital") ? "HOSPITAL" : "DOCTOR",
                                    "rawQuery", query, "latitude", -23.5505, "longitude", -46.6333))))
                    .andExpect(status().isCreated());
            Thread.sleep(5);
        }

        mockMvc.perform(get("/api/v1/users/me/history").header("X-User-Id", userId).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].rawQuery").value("cardiologista num raio de 3 km"))
                .andExpect(jsonPath("$.items[0].requestType").value("DOCTOR"))
                .andExpect(jsonPath("$.items[0].latitude").value(-23.5505));
    }

    @Test
    void historyForUnknownUserIsStoredAnonymously() throws Exception {
        mockMvc.perform(post("/internal/v1/history").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userId", UUID.randomUUID().toString(), "requestType", "HOSPITAL",
                                "rawQuery", "hospital", "latitude", -23.5, "longitude", -46.6))))
                .andExpect(status().isCreated());

        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM recommendation_history WHERE user_id IS NULL AND raw_query = 'hospital'", Long.class))
                .isPositive();
    }

    @Test
    void historyValidatesPayload() throws Exception {
        mockMvc.perform(post("/internal/v1/history").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("requestType", "HOSPITAL", "rawQuery", "", "latitude", 200, "longitude", 0))))
                .andExpect(status().isBadRequest());
    }
}
