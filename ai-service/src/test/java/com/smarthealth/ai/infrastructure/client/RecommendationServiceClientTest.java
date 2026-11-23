package com.smarthealth.ai.infrastructure.client;

import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.application.port.RankingUnavailableException;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static com.smarthealth.ai.TestFixtures.SAO_PAULO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RecommendationServiceClientTest {

    private final RestClient.Builder builder = RestClient.builder().baseUrl("http://recommendation");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final RecommendationServiceClient client = new RecommendationServiceClient(builder.build());

    private static final SearchIntent CARDIOLOGY =
            SearchIntent.search(EstablishmentType.DOCTOR, MedicalSpecialty.CARDIOLOGY, SAO_PAULO, 5000);

    @Test
    void sendsStructuredIntentAndParsesRanking() {
        server.expect(requestTo("http://recommendation/api/v1/rankings"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"type":"DOCTOR","specialty":"CARDIOLOGY","latitude":-23.5505,"longitude":-46.6333,"radiusMeters":5000}
                        """))
                .andRespond(withSuccess("""
                        {"recommendations":[{"rank":1,"id":"x","name":"Clínica X","address":"Rua 1","latitude":-23.55,
                          "longitude":-46.63,"distanceMeters":800,"rating":4.6,"userRatingCount":50,"openNow":true,
                          "score":0.87,"scoreBreakdown":{"distance":0.84}}],"totalFound":4}
                        """, MediaType.APPLICATION_JSON));

        RankingResult result = client.rank(CARDIOLOGY);

        assertThat(result.totalFound()).isEqualTo(4);
        assertThat(result.places()).singleElement().satisfies(p -> {
            assertThat(p.name()).isEqualTo("Clínica X");
            assertThat(p.distanceMeters()).isEqualTo(800);
            assertThat(p.score()).isEqualTo(0.87);
        });
        server.verify();
    }

    @Test
    void wrapsHttpErrors() {
        server.expect(requestTo("http://recommendation/api/v1/rankings")).andRespond(withServiceUnavailable());

        assertThatThrownBy(() -> client.rank(CARDIOLOGY)).isInstanceOf(RankingUnavailableException.class);
    }
}
