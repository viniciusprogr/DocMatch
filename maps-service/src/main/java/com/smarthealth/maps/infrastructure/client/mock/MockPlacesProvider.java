package com.smarthealth.maps.infrastructure.client.mock;

import com.smarthealth.maps.application.port.PlacesProvider;
import com.smarthealth.maps.domain.entity.Place;
import com.smarthealth.maps.domain.valueobject.GeoPoint;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Fornecedor fictício para desenvolvimento local e demonstrações sem chave da Google (MAPS_PROVIDER=mock).
 * Gera estabelecimentos determinísticos ao redor do centro da busca. NÃO usar em produção.
 */
public class MockPlacesProvider implements PlacesProvider {

    private static final double METERS_PER_DEGREE_LAT = 111_320.0;

    /** nome, deslocamento norte (m), deslocamento leste (m), avaliação, nº de avaliações, categoria. */
    private record Sample(String name, double northMeters, double eastMeters, double rating, int ratings, PlaceCategory category) {
    }

    private static final List<Sample> SAMPLES = List.of(
            new Sample("Hospital Exemplo Central", 900, 700, 4.7, 2100, PlaceCategory.HOSPITAL),
            new Sample("Hospital Exemplo Norte", 2300, -500, 4.8, 950, PlaceCategory.HOSPITAL),
            new Sample("Hospital Exemplo Sul", -3800, 1500, 4.5, 3200, PlaceCategory.HOSPITAL),
            new Sample("Pronto-Socorro Exemplo 24h", -600, -400, 3.9, 410, PlaceCategory.HOSPITAL),
            new Sample("Hospital Exemplo Distante", 12000, 9000, 4.9, 1500, PlaceCategory.HOSPITAL),
            new Sample("Clínica Exemplo de Cardiologia", 500, 300, 4.6, 180, PlaceCategory.DOCTOR),
            new Sample("Dr. Exemplo - Cardiologista", 1800, -1200, 4.9, 75, PlaceCategory.DOCTOR),
            new Sample("Consultório Exemplo de Pediatria", -900, 600, 4.4, 220, PlaceCategory.DOCTOR),
            new Sample("Clínica Exemplo de Dermatologia", 2500, 2500, 4.2, 130, PlaceCategory.DOCTOR),
            new Sample("Centro Médico Exemplo - Clínico Geral", -300, -1500, 4.0, 560, PlaceCategory.DOCTOR),
            new Sample("Clínica Exemplo de Ortopedia", 3100, -800, 4.3, 95, PlaceCategory.DOCTOR),
            new Sample("Consultório Exemplo de Psicologia", 700, 1900, 4.8, 60, PlaceCategory.DOCTOR)
    );

    @Override
    public List<Place> nearbySearch(PlaceCategory category, SearchArea area) {
        return SAMPLES.stream()
                .filter(s -> s.category() == category)
                .map(s -> toPlace(s, area.center()))
                .toList();
    }

    @Override
    public List<Place> textSearch(String textQuery, PlaceCategory category, SearchArea area) {
        String term = stem(textQuery);
        return SAMPLES.stream()
                .filter(s -> category == null || s.category() == category)
                .filter(s -> term.isBlank() || normalize(s.name()).contains(term))
                .map(s -> toPlace(s, area.center()))
                .toList();
    }

    @Override
    public Optional<Place> placeDetails(String placeId) {
        if (placeId == null || !placeId.startsWith("mock:")) {
            return Optional.empty();
        }
        String[] parts = placeId.split(":");
        if (parts.length != 4) {
            return Optional.empty();
        }
        try {
            int index = Integer.parseInt(parts[1]);
            GeoPoint center = new GeoPoint(Double.parseDouble(parts[2]), Double.parseDouble(parts[3]));
            return index >= 0 && index < SAMPLES.size()
                    ? Optional.of(toPlace(SAMPLES.get(index), center))
                    : Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static Place toPlace(Sample s, GeoPoint center) {
        double lat = center.latitude() + s.northMeters() / METERS_PER_DEGREE_LAT;
        double lng = center.longitude()
                + s.eastMeters() / (METERS_PER_DEGREE_LAT * Math.cos(Math.toRadians(center.latitude())));
        String id = "mock:%d:%s:%s".formatted(SAMPLES.indexOf(s), center.latitude(), center.longitude());
        List<String> types = s.category() == PlaceCategory.HOSPITAL
                ? List.of("hospital", "health", "point_of_interest")
                : List.of("doctor", "health", "point_of_interest");
        return new Place(id, s.name(), "Endereço de exemplo, " + (SAMPLES.indexOf(s) + 100), new GeoPoint(lat, lng),
                s.rating(), s.ratings(), types, "OPERATIONAL", true, "(11) 0000-0000",
                List.of("segunda a sexta: 08:00–18:00"), null, null);
    }

    /** Usa os 6 primeiros caracteres do termo ("cardiologista" -> "cardio") para casar com os nomes. */
    private static String stem(String text) {
        String normalized = normalize(text).trim();
        return normalized.length() > 6 ? normalized.substring(0, 6) : normalized;
    }

    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }
}
