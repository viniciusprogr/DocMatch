package com.smarthealth.ai.domain.valueobject;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Especialidades médicas reconhecidas pelo sistema.
 * <p>
 * As palavras-chave reconhecem apenas o NOME da especialidade/profissional
 * ("cardiologista", "pediatra"). O sistema não mapeia sintomas para especialidades,
 * pois isso seria triagem clínica, vedada pela seção 8 da especificação.
 */
public enum MedicalSpecialty {
    CARDIOLOGY("Cardiologia", "cardiologista", List.of("cardiolog")),
    PEDIATRICS("Pediatria", "pediatra", List.of("pediatr")),
    DERMATOLOGY("Dermatologia", "dermatologista", List.of("dermatolog")),
    ORTHOPEDICS("Ortopedia", "ortopedista", List.of("ortoped")),
    GYNECOLOGY("Ginecologia", "ginecologista", List.of("ginecolog")),
    OBSTETRICS("Obstetrícia", "obstetra", List.of("obstetr")),
    NEUROLOGY("Neurologia", "neurologista", List.of("neurolog")),
    OPHTHALMOLOGY("Oftalmologia", "oftalmologista", List.of("oftalmolog", "oculista")),
    OTOLARYNGOLOGY("Otorrinolaringologia", "otorrinolaringologista", List.of("otorrino")),
    PSYCHIATRY("Psiquiatria", "psiquiatra", List.of("psiquiatr")),
    PSYCHOLOGY("Psicologia", "psicólogo", List.of("psicolog")),
    ENDOCRINOLOGY("Endocrinologia", "endocrinologista", List.of("endocrin")),
    GASTROENTEROLOGY("Gastroenterologia", "gastroenterologista", List.of("gastroenterolog", "gastro ")),
    UROLOGY("Urologia", "urologista", List.of("urolog")),
    ONCOLOGY("Oncologia", "oncologista", List.of("oncolog")),
    PULMONOLOGY("Pneumologia", "pneumologista", List.of("pneumolog")),
    NEPHROLOGY("Nefrologia", "nefrologista", List.of("nefrolog")),
    RHEUMATOLOGY("Reumatologia", "reumatologista", List.of("reumatolog")),
    GERIATRICS("Geriatria", "geriatra", List.of("geriatr")),
    GENERAL_PRACTICE("Clínica Geral", "clínico geral", List.of("clinico geral", "clinica geral", "medico de familia")),
    DENTISTRY("Odontologia", "dentista", List.of("dentista", "odontolog")),
    NUTRITION("Nutrição", "nutricionista", List.of("nutricionista", "nutrolog"));

    private final String displayName;
    private final String searchTerm;
    private final List<String> keywords;

    MedicalSpecialty(String displayName, String searchTerm, List<String> keywords) {
        this.displayName = displayName;
        this.searchTerm = searchTerm;
        this.keywords = keywords;
    }

    public String displayName() {
        return displayName;
    }

    /** Termo em português usado na busca textual de locais (Maps Service). */
    public String searchTerm() {
        return searchTerm;
    }

    /** Palavras-chave já normalizadas (minúsculas, sem acento). */
    public List<String> keywords() {
        return keywords;
    }

    /** Converte de forma tolerante (ex.: "cardiology", " CARDIOLOGY ") sem lançar exceção. */
    public static Optional<MedicalSpecialty> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String normalized = code.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        return Arrays.stream(values()).filter(s -> s.name().equals(normalized)).findFirst();
    }
}
