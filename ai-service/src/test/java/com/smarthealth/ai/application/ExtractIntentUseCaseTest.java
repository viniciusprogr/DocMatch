package com.smarthealth.ai.application;

import com.smarthealth.ai.application.port.ExtractedIntent;
import com.smarthealth.ai.application.port.IntentExtractor;
import com.smarthealth.ai.application.usecase.ExtractIntentUseCase;
import com.smarthealth.ai.domain.entity.IntentStatus;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.service.EmergencyDetector;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.GeoLocation;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;
import com.smarthealth.ai.infrastructure.config.SearchProperties;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ExtractIntentUseCaseTest {

    private static final GeoLocation SAO_PAULO = new GeoLocation(-23.5505, -46.6333);
    private static final SearchProperties LIMITS = new SearchProperties(5000, 100, 50000);

    private static ExtractIntentUseCase useCase(IntentExtractor extractor) {
        return new ExtractIntentUseCase(extractor, new EmergencyDetector(), LIMITS);
    }

    @Test
    void emergencyShortCircuitsBeforeCallingExtractor() {
        AtomicInteger calls = new AtomicInteger();
        IntentExtractor extractor = q -> {
            calls.incrementAndGet();
            return ExtractedIntent.empty();
        };

        SearchIntent intent = useCase(extractor).execute("meu pai está com dor no peito", SAO_PAULO, null);

        assertThat(intent.status()).isEqualTo(IntentStatus.EMERGENCY);
        assertThat(calls).hasValue(0);
    }

    @Test
    void emergencyFlaggedByExtractorIsRespected() {
        var intent = useCase(q -> new ExtractedIntent(EstablishmentType.HOSPITAL, null, null, true))
                .execute("algo", SAO_PAULO, null);

        assertThat(intent.status()).isEqualTo(IntentStatus.EMERGENCY);
    }

    @Test
    void specialtyWithoutTypeBecomesDoctorSearch() {
        SearchIntent intent = useCase(q -> new ExtractedIntent(null, MedicalSpecialty.CARDIOLOGY, null, false))
                .execute("cardiologista", SAO_PAULO, null);

        assertThat(intent.status()).isEqualTo(IntentStatus.SEARCH);
        assertThat(intent.type()).isEqualTo(EstablishmentType.DOCTOR);
        assertThat(intent.radiusMeters()).isEqualTo(5000);
    }

    @Test
    void unknownTypeNeedsClarification() {
        assertThat(useCase(q -> ExtractedIntent.empty()).execute("oi", SAO_PAULO, null).status())
                .isEqualTo(IntentStatus.NEEDS_CLARIFICATION);
    }

    @Test
    void radiusPriorityIsTextThenRequestThenDefaultAndIsClamped() {
        var fromText = useCase(q -> new ExtractedIntent(EstablishmentType.HOSPITAL, null, 3000, false));
        var fromRequest = useCase(q -> new ExtractedIntent(EstablishmentType.HOSPITAL, null, null, false));
        var tooLarge = useCase(q -> new ExtractedIntent(EstablishmentType.HOSPITAL, null, 900_000, false));

        assertThat(fromText.execute("x", SAO_PAULO, 10000).radiusMeters()).isEqualTo(3000);
        assertThat(fromRequest.execute("x", SAO_PAULO, 10000).radiusMeters()).isEqualTo(10000);
        assertThat(fromRequest.execute("x", SAO_PAULO, null).radiusMeters()).isEqualTo(5000);
        assertThat(tooLarge.execute("x", SAO_PAULO, null).radiusMeters()).isEqualTo(50000);
    }
}
