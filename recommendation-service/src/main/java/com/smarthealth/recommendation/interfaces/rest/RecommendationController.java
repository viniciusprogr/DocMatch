package com.smarthealth.recommendation.interfaces.rest;

import com.smarthealth.recommendation.application.dto.RecommendationRequest;
import com.smarthealth.recommendation.application.dto.RecommendationResponse;
import com.smarthealth.recommendation.application.usecase.RecommendEstablishmentsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API interna consumida pelo AI Service (não exposta pelo API Gateway). */
@Tag(name = "Ranking", description = "Regras de negócio e ranking determinístico")
@RestController
@RequestMapping("/api/v1/rankings")
public class RecommendationController {

    private final RecommendEstablishmentsUseCase useCase;

    public RecommendationController(RecommendEstablishmentsUseCase useCase) {
        this.useCase = useCase;
    }

    @Operation(summary = "Busca, filtra e ordena estabelecimentos pela fórmula de score")
    @PostMapping
    public RecommendationResponse rank(@Valid @RequestBody RecommendationRequest request) {
        return RecommendationResponse.from(useCase.execute(request.toCriteria()));
    }
}
