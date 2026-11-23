package com.smarthealth.recommendation.application.port;

/** O Maps Service (ou o fornecedor de mapas por trás dele) não pôde ser consultado. */
public class MapsUnavailableException extends RuntimeException {

    public MapsUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
