package com.smarthealth.maps.interfaces.rest;

import com.smarthealth.maps.application.dto.PlaceResponse;
import com.smarthealth.maps.application.dto.PlacesSearchResponse;
import com.smarthealth.maps.application.usecase.GetPlaceDetailsUseCase;
import com.smarthealth.maps.application.usecase.SearchPlacesUseCase;
import com.smarthealth.maps.application.usecase.SearchPlacesUseCase.PlacesResult;
import com.smarthealth.maps.domain.valueobject.GeoPoint;
import com.smarthealth.maps.domain.valueobject.PlaceCategory;
import com.smarthealth.maps.domain.valueobject.SearchArea;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;


/** API interna consumida pelo Recommendation Service (não exposta pelo API Gateway). */
@Tag(name = "Places", description = "Abstração do fornecedor de mapas")
@Validated
@RestController
@RequestMapping("/api/v1/places")
public class PlacesController {

    private final SearchPlacesUseCase searchPlaces;
    private final GetPlaceDetailsUseCase placeDetails;

    public PlacesController(SearchPlacesUseCase searchPlaces, GetPlaceDetailsUseCase placeDetails) {
        this.searchPlaces = searchPlaces;
        this.placeDetails = placeDetails;
    }

    @Operation(summary = "Nearby Search - estabelecimentos de uma categoria no raio informado")
    @GetMapping("/nearby")
    public PlacesSearchResponse nearby(
            @RequestParam PlaceCategory category,
            @RequestParam @DecimalMin("-90.0") @DecimalMax("90.0") double latitude,
            @RequestParam @DecimalMin("-180.0") @DecimalMax("180.0") double longitude,
            @RequestParam(defaultValue = "5000") @Min(1) @Max(SearchArea.MAX_RADIUS_METERS) int radiusMeters) {
        return toResponse(searchPlaces.nearby(category, area(latitude, longitude, radiusMeters)));
    }

    @Operation(summary = "Text Search - busca textual (ex.: \"cardiologista\") priorizando o raio informado")
    @GetMapping("/search")
    public PlacesSearchResponse search(
            @RequestParam @NotBlank @Size(max = 200) String query,
            @RequestParam(required = false) PlaceCategory category,
            @RequestParam @DecimalMin("-90.0") @DecimalMax("90.0") double latitude,
            @RequestParam @DecimalMin("-180.0") @DecimalMax("180.0") double longitude,
            @RequestParam(defaultValue = "5000") @Min(1) @Max(SearchArea.MAX_RADIUS_METERS) int radiusMeters) {
        return toResponse(searchPlaces.text(query, category, area(latitude, longitude, radiusMeters)));
    }

    @Operation(summary = "Place Details - endereço, avaliação, telefone e horário de funcionamento")
    @GetMapping("/{placeId}")
    public PlaceResponse details(@PathVariable String placeId) {
        return placeDetails.execute(placeId)
                .map(PlaceResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estabelecimento não encontrado"));
    }

    private static SearchArea area(double latitude, double longitude, int radiusMeters) {
        return new SearchArea(new GeoPoint(latitude, longitude), radiusMeters);
    }

    private static PlacesSearchResponse toResponse(PlacesResult result) {
        return new PlacesSearchResponse(result.places().stream().map(PlaceResponse::from).toList(), result.stale());
    }
}
