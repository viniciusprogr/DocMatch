package com.smarthealth.recommendation.interfaces;

import com.smarthealth.recommendation.application.port.MapsUnavailableException;
import com.smarthealth.recommendation.application.port.PlacesGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static com.smarthealth.recommendation.TestData.establishment;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RecommendationControllerTest {

    private static final String HOSPITAL_REQUEST = """
            {"type":"HOSPITAL","latitude":-23.5505,"longitude":-46.6333,"radiusMeters":5000}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlacesGateway placesGateway;

    @Test
    void returnsRankedHospitals() throws Exception {
        when(placesGateway.findNearby(any(), any(), anyInt())).thenReturn(List.of(
                establishment("b", "Hospital B", 2400, 4.8, 900),
                establishment("a", "Hospital A", 1200, 4.7, 900)));

        mockMvc.perform(post("/api/v1/rankings").contentType(MediaType.APPLICATION_JSON).content(HOSPITAL_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFound").value(2))
                .andExpect(jsonPath("$.recommendations[0].rank").value(1))
                .andExpect(jsonPath("$.recommendations[0].name").value("Hospital A"))
                .andExpect(jsonPath("$.recommendations[0].distanceMeters").value(1200))
                .andExpect(jsonPath("$.recommendations[0].scoreBreakdown.distance").value(0.76))
                .andExpect(jsonPath("$.recommendations[1].name").value("Hospital B"))
                .andExpect(jsonPath("$.weights.distance").value(0.40))
                .andExpect(jsonPath("$.weights.specialty").value(0.10));
    }

    @Test
    void mapsOutageBecomes503() throws Exception {
        when(placesGateway.findNearby(any(), any(), anyInt()))
                .thenThrow(new MapsUnavailableException("down", new RuntimeException()));

        mockMvc.perform(post("/api/v1/rankings").contentType(MediaType.APPLICATION_JSON).content(HOSPITAL_REQUEST))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void validatesRequest() throws Exception {
        mockMvc.perform(post("/api/v1/rankings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"HOSPITAL\",\"latitude\":-23.5,\"longitude\":-46.6,\"radiusMeters\":10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.radiusMeters").exists());
        mockMvc.perform(post("/api/v1/rankings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"PADARIA\",\"latitude\":-23.5,\"longitude\":-46.6,\"radiusMeters\":1000}"))
                .andExpect(status().isBadRequest());
    }
}
