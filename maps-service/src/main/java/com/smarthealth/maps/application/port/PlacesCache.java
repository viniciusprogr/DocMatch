package com.smarthealth.maps.application.port;

import com.smarthealth.maps.domain.entity.Place;

import java.util.List;
import java.util.Optional;

/**
 * Cache de consultas (Especificação 5.2).
 * <ul>
 *   <li>fresh: resultados recentes (TTL curto), evitam chamadas repetidas à Google;</li>
 *   <li>stale: última resposta conhecida (TTL longo), usada como fallback quando o fornecedor falha (seção 5.1).</li>
 * </ul>
 */
public interface PlacesCache {

    Optional<List<Place>> getFresh(String key);

    Optional<List<Place>> getStale(String key);

    void put(String key, List<Place> places);
}
