package com.smarthealth.ai.infrastructure.ai;

import com.smarthealth.ai.application.port.ExtractedIntent;
import com.smarthealth.ai.application.port.IntentExtractor;
import com.smarthealth.ai.domain.service.EmergencyDetector;
import com.smarthealth.ai.domain.service.RadiusParser;
import com.smarthealth.ai.domain.service.TextNormalizer;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Extrator determinístico baseado em palavras-chave.
 * Usado quando o LLM está desabilitado ou indisponível (fallback), garantindo
 * que o serviço continue respondendo sem depender de um provedor externo.
 */
public class RuleBasedIntentExtractor implements IntentExtractor {

    private static final List<String> HOSPITAL_KEYWORDS = List.of(
            " hospita", " pronto socorro", " pronto atendimento", " upa ", " maternidade", " santa casa");
    private static final List<String> DOCTOR_KEYWORDS = List.of(
            " medic", " doutor", " doutora", " especialista", " consultorio", " consulta ");

    private final EmergencyDetector emergencyDetector = new EmergencyDetector();
    private final RadiusParser radiusParser = new RadiusParser();

    @Override
    public ExtractedIntent extract(String query) {
        String text = TextNormalizer.normalize(query);

        Optional<MedicalSpecialty> specialty = Arrays.stream(MedicalSpecialty.values())
                .filter(s -> s.keywords().stream().anyMatch(text::contains))
                .findFirst();

        EstablishmentType type = null;
        if (HOSPITAL_KEYWORDS.stream().anyMatch(text::contains)) {
            type = EstablishmentType.HOSPITAL;
        } else if (specialty.isPresent() || DOCTOR_KEYWORDS.stream().anyMatch(text::contains)) {
            type = EstablishmentType.DOCTOR;
        }

        OptionalInt radius = radiusParser.parseMeters(query);
        return new ExtractedIntent(
                type,
                specialty.orElse(null),
                radius.isPresent() ? radius.getAsInt() : null,
                emergencyDetector.isEmergency(query));
    }
}
