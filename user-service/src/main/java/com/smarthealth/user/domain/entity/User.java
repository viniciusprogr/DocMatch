package com.smarthealth.user.domain.entity;

import com.smarthealth.user.domain.valueobject.Email;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/** Usuário da plataforma. {@code id} e {@code createdAt} são nulos até a persistência. */
public record User(UUID id, String name, Email email, String passwordHash, OffsetDateTime createdAt) {

    public static final int MAX_NAME_LENGTH = 100;

    public User {
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(passwordHash, "passwordHash");
        if (name == null || name.isBlank() || name.trim().length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Nome deve ter entre 1 e " + MAX_NAME_LENGTH + " caracteres");
        }
        name = name.trim();
    }

    public static User newUser(String name, Email email, String passwordHash) {
        return new User(null, name, email, passwordHash, null);
    }
}
