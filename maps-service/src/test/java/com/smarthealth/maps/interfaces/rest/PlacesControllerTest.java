package com.smarthealth.maps.interfaces.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Usa o fornecedor fictício (maps.provider=mock em src/test/resources). */
@SpringBootTest
@AutoConfigureMockMvc
class PlacesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void nearbyReturnsHospitals() throws Exception {
        mockMvc.perform(get("/api/v1/places/nearby")
                        .param("category", "HOSPITAL")
                        .param("latitude", "-23.5505")
                        .param("longitude", "-46.6333")
                        .param("radiusMeters", "5000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.places", hasSize(5)))
                .andExpect(jsonPath("$.places[*].types", everyItem(hasItem("hospital"))))
                .andExpect(jsonPath("$.stale").value(false));
    }

    @Test
    void textSearchFiltersBySpecialty() throws Exception {
        mockMvc.perform(get("/api/v1/places/search")
                        .param("query", "cardiologista")
                        .param("category", "DOCTOR")
                        .param("latitude", "-23.5505")
                        .param("longitude", "-46.6333"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.places", hasSize(2)));
    }

    @Test
    void detailsReturnsPlace() throws Exception {
        mockMvc.perform(get("/api/v1/places/mock:0:-23.5505:-46.6333"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", startsWith("Hospital")))
                .andExpect(jsonPath("$.phoneNumber").exists());
    }

    @Test
    void unknownPlaceIs404() throws Exception {
        mockMvc.perform(get("/api/v1/places/nao-existe")).andExpect(status().isNotFound());
    }

    @Test
    void invalidParametersAre400() throws Exception {
        mockMvc.perform(get("/api/v1/places/nearby")
                        .param("category", "HOSPITAL")
                        .param("latitude", "200")
                        .param("longitude", "-46.6"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/places/nearby")
                        .param("category", "PADARIA")
                        .param("latitude", "-23.5")
                        .param("longitude", "-46.6"))
                .andExpect(status().isBadRequest());
    }
}
