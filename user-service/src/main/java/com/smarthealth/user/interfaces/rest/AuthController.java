package com.smarthealth.user.interfaces.rest;

import com.smarthealth.user.application.dto.AuthDtos.LoginRequest;
import com.smarthealth.user.application.dto.AuthDtos.RegisterRequest;
import com.smarthealth.user.application.dto.AuthDtos.TokenResponse;
import com.smarthealth.user.application.dto.AuthDtos.UserResponse;
import com.smarthealth.user.application.usecase.AuthUseCases;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthUseCases auth;

    public AuthController(AuthUseCases auth) {
        this.auth = auth;
    }

    @Operation(summary = "Cria uma conta")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(auth.register(request.name(), request.email(), request.password()));
    }

    @Operation(summary = "Autentica e devolve um token JWT (Bearer) para usar no API Gateway")
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        var token = auth.login(request.email(), request.password());
        return new TokenResponse(token.value(), "Bearer", token.expiresInSeconds());
    }
}
