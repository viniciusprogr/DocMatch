package com.smarthealth.maps.infrastructure.resilience;

import com.smarthealth.maps.application.port.MapsProviderException;

import java.util.function.Predicate;

/** Repete apenas falhas transitórias (timeout, rede, 5xx, 429). Referenciado em application.yml. */
public class TransientFailurePredicate implements Predicate<Throwable> {

    @Override
    public boolean test(Throwable throwable) {
        return throwable instanceof MapsProviderException e && e.isTransientFailure();
    }
}
