package com.smarthealth.ai.interfaces;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IntentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsStructuredIntentInSpecFormat() throws Exception {
        mockMvc.perform(post("/api/v1/recommendations/intent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"Quero um cardiologista perto de mim.","latitude":-23.5505,"longitude":-46.6333}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("DOCTOR"))
                .andExpect(jsonPath("$.specialty").value("CARDIOLOGY"))
                .andExpect(jsonPath("$.latitude").value(-23.5505))
                .andExpect(jsonPath("$.longitude").value(-46.6333))
                .andExpect(jsonPath("$.radiusMeters").value(5000));
    }

    @Test
    void rejectsInvalidCoordinates() throws Exception {
        mockMvc.perform(post("/api/v1/recommendations/intent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"hospital","latitude":123,"longitude":-46.6}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.latitude").exists());
    }

    @Test
    void malformedJsonIsProblemDetail() throws Exception {
        mockMvc.perform(post("/api/v1/recommendations/intent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{nao e json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Corpo da requisição inválido. Envie JSON em UTF-8."));
    }
}
