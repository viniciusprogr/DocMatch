package com.smarthealth.ai.domain;

import com.smarthealth.ai.domain.service.EmergencyDetector;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class EmergencyDetectorTest {

    private final EmergencyDetector detector = new EmergencyDetector();

    @ParameterizedTest
    @ValueSource(strings = {
            "Estou com uma dor forte no peito",
            "acho que meu pai está tendo um AVC",
            "Não consigo respirar direito",
            "minha mãe desmaiou agora",
            "sangramento intenso na perna",
            "quero tirar minha vida",
            "Dor no peito."
    })
    void detectsLifeThreateningSituations(String text) {
        assertThat(detector.isEmergency(text)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Quero um cardiologista perto de mim",
            "Preciso de um hospital próximo",
            "pronto-socorro 24h num raio de 3 km",
            "dermatologista avaliado"
    })
    void ignoresRegularSearches(String text) {
        assertThat(detector.isEmergency(text)).isFalse();
    }
}
