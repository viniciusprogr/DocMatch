package com.smarthealth.maps.application.port;

/**
 * Falha ao consultar o fornecedor de mapas.
 * {@code transientFailure} indica falhas que podem ser resolvidas com nova tentativa
 * (timeout, erro de rede, HTTP 5xx ou 429). Erros 4xx não são repetidos.
 */
public class MapsProviderException extends RuntimeException {

    private final boolean transientFailure;

    public MapsProviderException(String message) {
        this(message, null, false);
    }

    public MapsProviderException(String message, Throwable cause) {
        this(message, cause, true);
    }

    public MapsProviderException(String message, Throwable cause, boolean transientFailure) {
        super(message, cause);
        this.transientFailure = transientFailure;
    }

    public boolean isTransientFailure() {
        return transientFailure;
    }
}
