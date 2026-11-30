package com.smarthealth.ai.domain.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Normaliza texto livre em português: minúsculas, sem acentos e espaços colapsados. */
public final class TextNormalizer {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9.,]+");
    /** Pontuação que não separa casas decimais (ex.: "peito." vira "peito", mas "3,5" é preservado). */
    private static final Pattern NON_DECIMAL_PUNCTUATION = Pattern.compile("(?<![0-9])[.,]|[.,](?![0-9])");

    private TextNormalizer() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String withoutAccents = DIACRITICS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("");
        String cleaned = NON_ALPHANUMERIC.matcher(withoutAccents.toLowerCase(Locale.ROOT)).replaceAll(" ");
        cleaned = NON_DECIMAL_PUNCTUATION.matcher(cleaned).replaceAll(" ").replaceAll(" +", " ");
        // Espaços nas bordas permitem casar palavras inteiras com padrões do tipo " avc ".
        return " " + cleaned.trim() + " ";
    }
}
