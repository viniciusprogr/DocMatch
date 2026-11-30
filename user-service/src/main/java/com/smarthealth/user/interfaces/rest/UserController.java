package com.smarthealth.user.interfaces.rest;

import com.smarthealth.user.application.dto.AuthDtos.UserResponse;
import com.smarthealth.user.application.usecase.AuthUseCases;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints do usuário autenticado. O API Gateway valida o JWT e injeta o cabeçalho
 * {@code X-User-Id}; este serviço só é acessível pela rede interna.
 */
@Tag(name = "Usuário")
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    static final String USER_ID_HEADER = "X-User-Id";

    private final AuthUseCases auth;

    public UserController(AuthUseCases auth) {
        this.auth = auth;
    }

    @Operation(summary = "Perfil do usuário autenticado")
    @GetMapping("/me")
    public UserResponse me(@Parameter(hidden = true) @RequestHeader(USER_ID_HEADER) String userId) {
        return UserResponse.from(auth.profile(UserIds.parse(userId)));
    }
}
