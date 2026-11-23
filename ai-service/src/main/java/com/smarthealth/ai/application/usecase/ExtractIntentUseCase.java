package com.smarthealth.ai.application.usecase;

import com.smarthealth.ai.application.port.ExtractedIntent;
import com.smarthealth.ai.application.port.IntentExtractor;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.service.EmergencyDetector;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.GeoLocation;
import com.smarthealth.ai.infrastructure.config.SearchProperties;

/**
 * Converte o texto do usuário em uma {@link SearchIntent} validada.
 * <p>
 * Ordem das regras:
 * <ol>
 *   <li>Emergência (detector determinístico ou LLM) interrompe o fluxo (seção 8).</li>
 *   <li>Especialidade sem tipo implica busca por médico.</li>
 *   <li>Sem tipo identificado, o usuário precisa reformular o pedido.</li>
 *   <li>Raio: explícito no texto &gt; informado na requisição &gt; padrão, limitado aos valores permitidos.</li>
 * </ol>
 */
public class ExtractIntentUseCase {

    private final IntentExtractor extractor;
    private final EmergencyDetector emergencyDetector;
    private final SearchProperties searchProperties;

    public ExtractIntentUseCase(IntentExtractor extractor, EmergencyDetector emergencyDetector, SearchProperties searchProperties) {
        this.extractor = extractor;
        this.emergencyDetector = emergencyDetector;
        this.searchProperties = searchProperties;
    }

    public SearchIntent execute(String query, GeoLocation location, Integer requestedRadiusMeters) {
        int radius = resolveRadius(null, requestedRadiusMeters);

        // Verificação determinística antes de qualquer chamada ao LLM.
        if (emergencyDetector.isEmergency(query)) {
            return SearchIntent.emergency(location, radius);
        }

        ExtractedIntent extracted = extractor.extract(query);
        radius = resolveRadius(extracted.radiusMeters(), requestedRadiusMeters);

        if (extracted.emergency()) {
            return SearchIntent.emergency(location, radius);
        }

        EstablishmentType type = extracted.type();
        if (type == null && extracted.specialty() != null) {
            type = EstablishmentType.DOCTOR;
        }
        if (type == null) {
            return SearchIntent.needsClarification(location, radius);
        }
        return SearchIntent.search(type, extracted.specialty(), location, radius);
    }

    private int resolveRadius(Integer fromText, Integer fromRequest) {
        int radius;
        if (fromText != null) {
            radius = fromText;
        } else if (fromRequest != null) {
            radius = fromRequest;
        } else {
            radius = searchProperties.defaultRadiusMeters();
        }
        return Math.clamp(radius, searchProperties.minRadiusMeters(), searchProperties.maxRadiusMeters());
    }
}
