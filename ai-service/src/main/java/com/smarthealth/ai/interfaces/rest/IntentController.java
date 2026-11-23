package com.smarthealth.ai.interfaces.rest;

import com.smarthealth.ai.application.dto.RecommendationQueryRequest;
import com.smarthealth.ai.application.dto.StructuredIntentResponse;
import com.smarthealth.ai.application.usecase.ExtractIntentUseCase;
import com.smarthealth.ai.domain.valueobject.GeoLocation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Intenção", description = "Interpretação de linguagem natural")
@RestController
@RequestMapping("/api/v1/recommendations")
public class IntentController {

    private final ExtractIntentUseCase extractIntentUseCase;

    public IntentController(ExtractIntentUseCase extractIntentUseCase) {
        this.extractIntentUseCase = extractIntentUseCase;
    }

    @Operation(summary = "Extrai a intenção estruturada de um pedido em linguagem natural, sem executar a busca")
    @PostMapping("/intent")
    public StructuredIntentResponse extractIntent(@Valid @RequestBody RecommendationQueryRequest request) {
        GeoLocation location = new GeoLocation(request.latitude(), request.longitude());
        return StructuredIntentResponse.from(
                extractIntentUseCase.execute(request.query(), location, request.radiusMeters()));
    }
}
