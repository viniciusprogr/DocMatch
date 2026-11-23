package com.smarthealth.user.interfaces.rest;

import com.smarthealth.user.application.dto.ProfileDtos.HistoryRecordRequest;
import com.smarthealth.user.application.dto.ProfileDtos.PreferencesResponse;
import com.smarthealth.user.application.usecase.ProfileUseCases;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints internos consumidos pelo AI Service. Não são roteados pelo API Gateway. */
@Tag(name = "Interno")
@RestController
@RequestMapping("/internal/v1")
public class InternalController {

    private final ProfileUseCases profile;

    public InternalController(ProfileUseCases profile) {
        this.profile = profile;
    }

    @Operation(summary = "Registra uma solicitação de recomendação no histórico")
    @PostMapping("/history")
    @ResponseStatus(HttpStatus.CREATED)
    public void recordHistory(@Valid @RequestBody HistoryRecordRequest request) {
        profile.recordHistory(request.userId(), request.requestType(), request.rawQuery(), request.latitude(),
                request.longitude());
    }

    @Operation(summary = "Preferências de um usuário (ex.: raio de busca padrão)")
    @GetMapping("/users/{userId}/preferences")
    public PreferencesResponse preferences(@PathVariable String userId) {
        return PreferencesResponse.from(profile.getPreferences(UserIds.parse(userId)));
    }
}
