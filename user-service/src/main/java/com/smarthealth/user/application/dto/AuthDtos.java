package com.smarthealth.user.application.dto;

import com.smarthealth.user.domain.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @Schema(example = "Maria Silva") @NotBlank @Size(max = 100) String name,
            @Schema(example = "maria@example.com") @NotBlank @Email @Size(max = 150) String email,
            @Schema(example = "uma-senha-forte") @NotBlank @Size(min = 8, max = 72) String password
    ) {
        @Override
        public String toString() {
            return "RegisterRequest[name=%s, email=%s, password=***]".formatted(name, email);
        }
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
        @Override
        public String toString() {
            return "LoginRequest[email=%s, password=***]".formatted(email);
        }
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
    }

    public record UserResponse(UUID id, String name, String email, OffsetDateTime createdAt) {

        public static UserResponse from(User user) {
            return new UserResponse(user.id(), user.name(), user.email().value(), user.createdAt());
        }
    }
}
