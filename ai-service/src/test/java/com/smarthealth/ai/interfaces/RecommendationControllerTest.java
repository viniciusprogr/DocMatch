package com.smarthealth.ai.interfaces;

import com.smarthealth.ai.TestFixtures;
import com.smarthealth.ai.application.port.RankingGateway;
import com.smarthealth.ai.application.port.RankingUnavailableException;
import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RecommendationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RankingGateway rankingGateway;

    private static String body(String query) {
        return """
                {"query":"%s","latitude":-23.5505,"longitude":-46.6333}
                """.formatted(query);
    }

    @Test
    void hospitalFlowEndToEnd() throws Exception {
        when(rankingGateway.rank(any())).thenReturn(TestFixtures.specExampleRanking());

        mockMvc.perform(post("/api/v1/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content(body("Quero encontrar um hospital próximo de mim.")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SEARCH"))
                .andExpect(jsonPath("$.intent.type").value("HOSPITAL"))
                .andExpect(jsonPath("$.intent.radiusMeters").value(5000))
                .andExpect(jsonPath("$.recommendations", hasSize(3)))
                .andExpect(jsonPath("$.recommendations[0].name").value("Hospital A"))
                .andExpect(jsonPath("$.message", startsWith("O Hospital A é a opção mais próxima")))
                .andExpect(jsonPath("$.disclaimer", containsString("192")));
    }

    @Test
    void doctorFlowSendsSpecialtyToRanking() throws Exception {
        when(rankingGateway.rank(any())).thenReturn(new RankingResult(List.of(
                TestFixtures.place(1, "Dr. Exemplo - Cardiologista", 800, 4.9, 0.93)), 1));

        mockMvc.perform(post("/api/v1/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content(body("Quero um cardiologista perto de mim, num raio de 3 km")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent.type").value("DOCTOR"))
                .andExpect(jsonPath("$.intent.specialty").value("CARDIOLOGY"))
                .andExpect(jsonPath("$.intent.radiusMeters").value(3000))
                .andExpect(jsonPath("$.message", startsWith("Dr. Exemplo - Cardiologista é a opção mais próxima")));

        ArgumentCaptor<SearchIntent> intent = ArgumentCaptor.forClass(SearchIntent.class);
        verify(rankingGateway).rank(intent.capture());
        assertThat(intent.getValue().specialty()).isEqualTo(MedicalSpecialty.CARDIOLOGY);
    }

    @Test
    void emergencyInterruptsFlowWithoutRanking() throws Exception {
        mockMvc.perform(post("/api/v1/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content(body("meu pai está com dor no peito e falta de ar")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EMERGENCY"))
                .andExpect(jsonPath("$.message", containsString("SAMU (192)")))
                .andExpect(jsonPath("$.recommendations", hasSize(0)));

        verify(rankingGateway, never()).rank(any());
    }

    @Test
    void unclearRequestAsksForClarification() throws Exception {
        mockMvc.perform(post("/api/v1/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content(body("o que eu tenho se sinto tontura?")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEEDS_CLARIFICATION"));

        verify(rankingGateway, never()).rank(any());
    }

    @Test
    void rankingOutageReturnsFriendly503() throws Exception {
        when(rankingGateway.rank(any())).thenThrow(new RankingUnavailableException("down", new RuntimeException()));

        mockMvc.perform(post("/api/v1/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content(body("hospital perto de mim")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail", containsString("Tente novamente")));
    }
}
