package com.smarthealth.recommendation.domain.valueobject;

import java.util.List;

/**
 * Especialidades suportadas. Os códigos são o contrato com o AI Service.
 * {@code searchTerm} é usado na busca textual e {@code nameKeywords} (sem acento, minúsculas)
 * para verificar se o estabelecimento corresponde à especialidade pedida.
 */
public enum MedicalSpecialty {
    CARDIOLOGY("cardiologista", List.of("cardio")),
    PEDIATRICS("pediatra", List.of("pediatr", "infantil", "crianca")),
    DERMATOLOGY("dermatologista", List.of("dermato", "pele")),
    ORTHOPEDICS("ortopedista", List.of("ortoped", "ortopedia", "traumato")),
    GYNECOLOGY("ginecologista", List.of("ginecolog", "mulher")),
    OBSTETRICS("obstetra", List.of("obstetr", "maternidade")),
    NEUROLOGY("neurologista", List.of("neuro")),
    OPHTHALMOLOGY("oftalmologista", List.of("oftalmo", "olhos", "oculista", "visao")),
    OTOLARYNGOLOGY("otorrinolaringologista", List.of("otorrino")),
    PSYCHIATRY("psiquiatra", List.of("psiquiatr", "saude mental")),
    PSYCHOLOGY("psicólogo", List.of("psicolog", "psicoterap")),
    ENDOCRINOLOGY("endocrinologista", List.of("endocrin")),
    GASTROENTEROLOGY("gastroenterologista", List.of("gastro")),
    UROLOGY("urologista", List.of("urolog")),
    ONCOLOGY("oncologista", List.of("oncolog", "cancer")),
    PULMONOLOGY("pneumologista", List.of("pneumo", "pulm")),
    NEPHROLOGY("nefrologista", List.of("nefro", "rim")),
    RHEUMATOLOGY("reumatologista", List.of("reumato")),
    GERIATRICS("geriatra", List.of("geriatr", "idoso")),
    GENERAL_PRACTICE("clínico geral", List.of("clinic", "medicina de familia", "saude da familia")),
    DENTISTRY("dentista", List.of("odonto", "dentist", "dental")),
    NUTRITION("nutricionista", List.of("nutri"));

    private final String searchTerm;
    private final List<String> nameKeywords;

    MedicalSpecialty(String searchTerm, List<String> nameKeywords) {
        this.searchTerm = searchTerm;
        this.nameKeywords = nameKeywords;
    }

    public String searchTerm() {
        return searchTerm;
    }

    public List<String> nameKeywords() {
        return nameKeywords;
    }
}
