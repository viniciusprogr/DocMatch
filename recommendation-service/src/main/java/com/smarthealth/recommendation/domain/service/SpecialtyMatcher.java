package com.smarthealth.recommendation.domain.service;

import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.valueobject.MedicalSpecialty;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Calcula o componente "Especialidade" do score (0..1).
 * <ul>
 *   <li>1.0 — nenhuma especialidade pedida, ou o nome/tipos do local confirmam a especialidade;</li>
 *   <li>0.5 — o local veio da busca textual pela especialidade, mas o nome não a confirma;</li>
 *   <li>0.0 — o local não tem relação identificável com a especialidade.</li>
 * </ul>
 */
public class SpecialtyMatcher {

    public static final double CONFIRMED = 1.0;
    public static final double INFERRED_FROM_SEARCH = 0.5;
    public static final double NONE = 0.0;

    public double match(Establishment establishment, MedicalSpecialty specialty, boolean foundBySpecialtySearch) {
        if (specialty == null) {
            return CONFIRMED;
        }
        String haystack = normalize(establishment.name() + " " + String.join(" ", establishment.types()).replace('_', ' '));
        boolean confirmed = specialty.nameKeywords().stream().anyMatch(haystack::contains);
        if (confirmed) {
            return CONFIRMED;
        }
        return foundBySpecialtySearch ? INFERRED_FROM_SEARCH : NONE;
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }
}
