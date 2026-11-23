package com.smarthealth.ai.infrastructure.ai;

import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.application.port.RankingResult.RankedPlace;
import com.smarthealth.ai.application.port.ResponseComposer;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Composição determinística da resposta, usando apenas os dados do ranking.
 * Segue o formato do exemplo da seção 1.3:
 * "O Hospital A é a opção mais próxima, a aproximadamente 1,2 km da localização informada, com avaliação de 4,7."
 */
public class TemplateResponseComposer implements ResponseComposer {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    @Override
    public String compose(String query, SearchIntent intent, RankingResult result) {
        List<RankedPlace> places = result.places();
        if (places.isEmpty()) {
            return "Não encontrei %s num raio de %s km da localização informada. Tente aumentar o raio de busca."
                    .formatted(subjectPlural(intent), km(intent.radiusMeters()));
        }

        RankedPlace best = places.getFirst();
        boolean bestIsClosest = places.stream()
                .min(Comparator.comparingLong(RankedPlace::distanceMeters))
                .map(closest -> closest.id().equals(best.id()))
                .orElse(true);

        StringBuilder message = new StringBuilder()
                .append(article(best.name())).append(best.name())
                .append(bestIsClosest ? " é a opção mais próxima" : " é a opção mais recomendada")
                .append(", a aproximadamente ").append(km(best.distanceMeters())).append(" km da localização informada")
                .append(ratingText(best.rating()))
                .append('.');

        if (places.size() > 1) {
            String others = places.subList(1, places.size()).stream()
                    .map(p -> "%s (%s km%s)".formatted(p.name(), km(p.distanceMeters()),
                            p.rating() == null ? "" : ", avaliação " + decimal(p.rating())))
                    .collect(Collectors.joining("; "));
            message.append(" Outras opções: ").append(others).append('.');
        }
        return message.toString();
    }

    private static String subjectPlural(SearchIntent intent) {
        if (intent.type() == EstablishmentType.HOSPITAL) {
            return "hospitais";
        }
        if (intent.specialty() != null) {
            return "profissionais de " + intent.specialty().displayName();
        }
        return "médicos";
    }

    /** "O Hospital A", mas sem artigo para nomes como "Dr. Fulano". */
    private static String article(String name) {
        String lower = name.toLowerCase(PT_BR);
        if (lower.startsWith("hospital") || lower.startsWith("pronto") || lower.startsWith("consultório")
                || lower.startsWith("centro")) {
            return "O ";
        }
        if (lower.startsWith("clínica") || lower.startsWith("clinica") || lower.startsWith("upa")
                || lower.startsWith("santa casa") || lower.startsWith("maternidade") || lower.startsWith("unidade")) {
            return "A ";
        }
        return "";
    }

    private static String ratingText(Double rating) {
        return rating == null ? ", ainda sem avaliações" : ", com avaliação de " + decimal(rating);
    }

    private static String km(long meters) {
        return decimal(meters / 1000.0);
    }

    private static String decimal(double value) {
        return new DecimalFormat("0.0", DecimalFormatSymbols.getInstance(PT_BR)).format(value);
    }
}
