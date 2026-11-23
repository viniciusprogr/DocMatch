package com.smarthealth.maps.domain.valueobject;

/**
 * Categoria de estabelecimento. {@code providerType} é o tipo usado na Google Places API
 * (Tabela A de tipos); outro fornecedor faria o próprio mapeamento.
 */
public enum PlaceCategory {
    HOSPITAL("hospital"),
    DOCTOR("doctor");

    private final String providerType;

    PlaceCategory(String providerType) {
        this.providerType = providerType;
    }

    public String providerType() {
        return providerType;
    }
}
