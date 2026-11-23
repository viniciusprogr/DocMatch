package com.smarthealth.ai.domain.service;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Detecção determinística de situações de risco de vida (Especificação 8).
 * <p>
 * Roda ANTES de qualquer chamada ao LLM, para que a orientação de emergência
 * nunca dependa da disponibilidade ou do julgamento do modelo. A lista é
 * propositalmente conservadora: um falso positivo apenas exibe o aviso do SAMU.
 */
public final class EmergencyDetector {

    private static final List<Pattern> PATTERNS = List.of(
            Pattern.compile(" dor (forte |intensa |muito forte )?no peito "),
            Pattern.compile(" infart"),
            Pattern.compile(" parada cardiac"),
            Pattern.compile(" avc "),
            Pattern.compile(" derrame "),
            Pattern.compile(" (nao consigo|nao estou conseguindo|dificuldade (para|pra)) respirar "),
            Pattern.compile(" falta de ar "),
            Pattern.compile(" sufoca"),
            Pattern.compile(" engasga"),
            Pattern.compile(" desmai"),
            Pattern.compile(" inconscien"),
            Pattern.compile(" desacordad"),
            Pattern.compile(" convuls"),
            Pattern.compile(" sangramento (intenso|forte|grave) "),
            Pattern.compile(" sangrando muito "),
            Pattern.compile(" hemorragia "),
            Pattern.compile(" overdose "),
            Pattern.compile(" envenen"),
            Pattern.compile(" intoxica"),
            Pattern.compile(" suicid"),
            Pattern.compile(" (me matar|tirar (a )?minha (propria )?vida|quero morrer) "),
            Pattern.compile(" (baleado|esfaqueado|atropelad)"),
            Pattern.compile(" risco de vida ")
    );

    public boolean isEmergency(String text) {
        String normalized = TextNormalizer.normalize(text);
        return PATTERNS.stream().anyMatch(p -> p.matcher(normalized).find());
    }
}
