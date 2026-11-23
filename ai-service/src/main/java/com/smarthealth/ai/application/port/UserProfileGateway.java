package com.smarthealth.ai.application.port;

import java.util.OptionalInt;

/**
 * Porta para o User Service. As operações são de melhor esforço: uma falha no
 * User Service nunca impede a recomendação.
 */
public interface UserProfileGateway {

    /** Raio de busca preferido do usuário, se houver. */
    OptionalInt preferredRadiusMeters(String userId);

    /** Registra a solicitação no histórico de forma assíncrona. */
    void recordHistory(HistoryRecord record);

    record HistoryRecord(String userId, String requestType, String rawQuery, double latitude, double longitude) {
    }
}
