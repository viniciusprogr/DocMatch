package com.smarthealth.ai.domain.service;

/** Textos fixos de governança clínica (Especificação 8). Não passam pelo LLM. */
public final class GovernanceMessages {

    public static final String DISCLAIMER = "O Smart Health Recommendation é uma ferramenta de descoberta geográfica "
            + "de locais de saúde. Não realiza diagnósticos, prescrições, triagem nem substitui uma consulta médica. "
            + "Em caso de emergência, ligue 192 (SAMU).";

    public static final String EMERGENCY = "ATENÇÃO: sua mensagem indica uma possível situação de emergência. "
            + "Ligue imediatamente para o SAMU (192) ou, se houver risco imediato, para os Bombeiros (193), "
            + "ou procure o pronto-socorro mais próximo. Não aguarde por uma recomendação nesta plataforma.";

    public static final String NEEDS_CLARIFICATION = "Não consegui identificar o que você procura. "
            + "Posso ajudar a encontrar hospitais ou médicos por especialidade perto de você. "
            + "Exemplos: \"hospital perto de mim\" ou \"cardiologista num raio de 3 km\". "
            + "Não indico especialidades a partir de sintomas, pois isso seria uma avaliação clínica.";

    private GovernanceMessages() {
    }
}
