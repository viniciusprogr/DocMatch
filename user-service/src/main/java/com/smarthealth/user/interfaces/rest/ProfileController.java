package com.smarthealth.user.interfaces.rest;

import com.smarthealth.user.application.dto.ProfileDtos.HistoryPageResponse;
import com.smarthealth.user.application.dto.ProfileDtos.PreferencesRequest;
import com.smarthealth.user.application.dto.ProfileDtos.PreferencesResponse;
import com.smarthealth.user.application.usecase.ProfileUseCases;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Usuário")
@Validated
@RestController
@RequestMapping("/api/v1/users/me")
public class ProfileController {

    private final ProfileUseCases profile;

    public ProfileController(ProfileUseCases profile) {
        this.profile = profile;
    }

    @Operation(summary = "Preferências de busca do usuário")
    @GetMapping("/preferences")
    public PreferencesResponse getPreferences(@Parameter(hidden = true) @RequestHeader(UserController.USER_ID_HEADER) String userId) {
        return PreferencesResponse.from(profile.getPreferences(UserIds.parse(userId)));
    }

    @Operation(summary = "Atualiza as preferências de busca (especialidade favorita e raio padrão)")
    @PutMapping("/preferences")
    public PreferencesResponse updatePreferences(@Parameter(hidden = true) @RequestHeader(UserController.USER_ID_HEADER) String userId,
                                                 @Valid @RequestBody PreferencesRequest request) {
        return PreferencesResponse.from(profile.updatePreferences(UserIds.parse(userId), request.favoriteSpecialty(),
                request.searchRadiusMeters()));
    }

    @Operation(summary = "Histórico de recomendações, mais recente primeiro")
    @GetMapping("/history")
    public HistoryPageResponse history(@Parameter(hidden = true) @RequestHeader(UserController.USER_ID_HEADER) String userId,
                                       @RequestParam(defaultValue = "0") @Min(0) int page,
                                       @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return HistoryPageResponse.from(profile.getHistory(UserIds.parse(userId), page, size));
    }
}
