package com.smarthealth.ai.infrastructure.client;

import com.smarthealth.ai.application.port.UserProfileGateway.HistoryRecord;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class UserServiceClientTest {

    private final RestClient.Builder builder = RestClient.builder().baseUrl("http://users");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    /** Executor síncrono para tornar o teste determinístico. */
    private final UserServiceClient client = new UserServiceClient(builder.build(), Runnable::run);

    @Test
    void readsPreferredRadius() {
        server.expect(requestTo("http://users/internal/v1/users/u1/preferences"))
                .andRespond(withSuccess("{\"favoriteSpecialty\":null,\"searchRadiusMeters\":3000}", MediaType.APPLICATION_JSON));

        assertThat(client.preferredRadiusMeters("u1")).hasValue(3000);
    }

    @Test
    void preferenceFailureFallsBackToDefault() {
        server.expect(requestTo("http://users/internal/v1/users/u1/preferences")).andRespond(withServerError());

        assertThat(client.preferredRadiusMeters("u1")).isEmpty();
        assertThat(client.preferredRadiusMeters(null)).isEmpty();
    }

    @Test
    void sendsHistoryRecord() {
        server.expect(requestTo("http://users/internal/v1/history"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"userId":"u1","requestType":"DOCTOR","rawQuery":"cardiologista","latitude":-23.5,"longitude":-46.6}
                        """))
                .andRespond(withStatus(org.springframework.http.HttpStatus.CREATED));

        client.recordHistory(new HistoryRecord("u1", "DOCTOR", "cardiologista", -23.5, -46.6));

        server.verify();
    }

    @Test
    void historyFailureIsSwallowed() {
        server.expect(requestTo("http://users/internal/v1/history")).andRespond(withServerError());

        assertThatCode(() -> client.recordHistory(new HistoryRecord(null, "HOSPITAL", "hospital", 0, 0)))
                .doesNotThrowAnyException();
    }
}
