package com.smarthealth.ai.interfaces.rest;

import com.smarthealth.ai.application.dto.RecommendationAnswerResponse;
import com.smarthealth.ai.application.dto.RecommendationQueryRequest;
import com.smarthealth.ai.application.usecase.RecommendUseCase;
import com.smarthealth.ai.domain.valueobject.GeoLocation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Recomendações", description = "Recomendação de hospitais e médicos a partir de linguagem natural")
@RestController
@RequestMapping("/api/v1/recommendations")
public class RecommendationController {

    /** Identidade do usuário autenticado, injetada pelo API Gateway. */
    static final String USER_ID_HEADER = "X-User-Id";

    private final RecommendUseCase recommendUseCase;

    public RecommendationController(RecommendUseCase recommendUseCase) {
        this.recommendUseCase = recommendUseCase;
    }

    @Operation(summary = "Interpreta o pedido, calcula o ranking e devolve a resposta em linguagem natural")
    @PostMapping
    public RecommendationAnswerResponse recommend(
            @Valid @RequestBody RecommendationQueryRequest request,
            @Parameter(hidden = true) @RequestHeader(value = USER_ID_HEADER, required = false) String userId) {
        var answer = recommendUseCase.execute(request.query(),
                new GeoLocation(request.latitude(), request.longitude()), request.radiusMeters(), userId);
        return RecommendationAnswerResponse.from(answer);
    }
}
