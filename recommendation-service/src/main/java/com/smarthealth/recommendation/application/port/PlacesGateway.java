package com.smarthealth.recommendation.application.port;

import com.smarthealth.recommendation.domain.entity.Establishment;
import com.smarthealth.recommendation.domain.valueobject.EstablishmentType;
import com.smarthealth.recommendation.domain.valueobject.GeoPoint;

import java.util.List;

/** Porta para o Maps Service. */
public interface PlacesGateway {

    List<Establishment> findNearby(EstablishmentType type, GeoPoint origin, int radiusMeters);

    List<Establishment> searchByText(String textQuery, EstablishmentType type, GeoPoint origin, int radiusMeters);
}
