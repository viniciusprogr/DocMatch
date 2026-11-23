package com.smarthealth.maps.application.port;

/** Falha ao consultar o fornecedor de mapas (timeout, erro HTTP, cota excedida etc.). */
public class MapsProviderException extends RuntimeException {

    public MapsProviderException(String message) {
        super(message);
    }

    public MapsProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
