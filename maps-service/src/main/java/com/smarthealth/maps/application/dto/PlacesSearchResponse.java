package com.smarthealth.maps.application.dto;

import java.util.List;

/**
 * Resultado de uma busca.
 *
 * @param stale true quando os dados vêm do armazenamento de contingência (fornecedor indisponível)
 */
public record PlacesSearchResponse(List<PlaceResponse> places, boolean stale) {
}
