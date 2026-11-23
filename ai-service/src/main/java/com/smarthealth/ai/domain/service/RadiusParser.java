package com.smarthealth.ai.domain.service;

import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extrai um raio de busca explícito do texto (ex.: "num raio de 3 km", "até 800 metros"). */
public final class RadiusParser {

    private static final Pattern RADIUS = Pattern.compile(
            " (\\d+(?:[.,]\\d+)?) ?(km|kms|quilometros?|kilometros?|m|metros?) ");

    public OptionalInt parseMeters(String text) {
        Matcher matcher = RADIUS.matcher(TextNormalizer.normalize(text));
        if (!matcher.find()) {
            return OptionalInt.empty();
        }
        double value = Double.parseDouble(matcher.group(1).replace(',', '.'));
        boolean kilometers = matcher.group(2).startsWith("k") || matcher.group(2).startsWith("q");
        return OptionalInt.of((int) Math.round(kilometers ? value * 1000 : value));
    }
}
