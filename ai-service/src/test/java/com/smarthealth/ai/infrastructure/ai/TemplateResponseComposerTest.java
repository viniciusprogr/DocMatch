package com.smarthealth.ai.infrastructure.ai;

import com.smarthealth.ai.application.port.RankingResult;
import com.smarthealth.ai.domain.entity.SearchIntent;
import com.smarthealth.ai.domain.valueobject.EstablishmentType;
import com.smarthealth.ai.domain.valueobject.MedicalSpecialty;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.smarthealth.ai.TestFixtures.SAO_PAULO;
import static com.smarthealth.ai.TestFixtures.hospitalIntent;
import static com.smarthealth.ai.TestFixtures.place;
import static com.smarthealth.ai.TestFixtures.specExampleRanking;
import static org.assertj.core.api.Assertions.assertThat;

class TemplateResponseComposerTest {

    private final TemplateResponseComposer composer = new TemplateResponseComposer();

    @Test
    void reproducesSpecExampleSentence() {
        String message = composer.compose("Quero encontrar um hospital próximo de mim.", hospitalIntent(), specExampleRanking());

        assertThat(message).startsWith(
                "O Hospital A é a opção mais próxima, a aproximadamente 1,2 km da localização informada, com avaliação de 4,7.");
        assertThat(message).contains("Outras opções: Hospital B (2,4 km, avaliação 4,8); Hospital C (4,1 km, avaliação 4,5).");
    }

    @Test
    void saysMostRecommendedWhenTopIsNotTheClosest() {
        var ranking = new RankingResult(List.of(
                place(1, "Hospital Bem Avaliado", 2000, 4.9, 0.9),
                place(2, "Hospital Perto", 300, 3.1, 0.7)), 2);

        assertThat(composer.compose("", hospitalIntent(), ranking))
                .startsWith("O Hospital Bem Avaliado é a opção mais recomendada, a aproximadamente 2,0 km");
    }

    @Test
    void explainsEmptyResultsWithSpecialty() {
        SearchIntent intent = SearchIntent.search(EstablishmentType.DOCTOR, MedicalSpecialty.CARDIOLOGY, SAO_PAULO, 3000);

        assertThat(composer.compose("", intent, new RankingResult(List.of(), 0)))
                .isEqualTo("Não encontrei profissionais de Cardiologia num raio de 3,0 km da localização informada. "
                        + "Tente aumentar o raio de busca.");
    }
}
