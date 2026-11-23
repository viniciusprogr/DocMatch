package com.smarthealth.user.application.usecase;

import com.smarthealth.user.application.port.PasswordHasher;
import com.smarthealth.user.application.port.TokenIssuer;
import com.smarthealth.user.application.port.TokenIssuer.IssuedToken;
import com.smarthealth.user.application.port.UserExceptions.EmailAlreadyRegistered;
import com.smarthealth.user.application.port.UserExceptions.InvalidCredentials;
import com.smarthealth.user.application.port.UserExceptions.UserNotFound;
import com.smarthealth.user.application.port.UserRepository;
import com.smarthealth.user.domain.entity.User;
import com.smarthealth.user.domain.valueobject.Email;

import java.util.Optional;
import java.util.UUID;

/** Cadastro, autenticação e consulta de perfil. */
public class AuthUseCases {

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final TokenIssuer tokenIssuer;
    /** Hash usado quando o e-mail não existe, para que o tempo de resposta não revele contas cadastradas. */
    private final String dummyHash;

    public AuthUseCases(UserRepository users, PasswordHasher passwordHasher, TokenIssuer tokenIssuer) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
        this.dummyHash = passwordHasher.hash(UUID.randomUUID().toString());
    }

    public User register(String name, String email, String rawPassword) {
        Email normalized = new Email(email);
        if (users.existsByEmail(normalized)) {
            throw new EmailAlreadyRegistered();
        }
        return users.save(User.newUser(name, normalized, passwordHasher.hash(rawPassword)));
    }

    public IssuedToken login(String email, String rawPassword) {
        Optional<User> user;
        try {
            user = users.findByEmail(new Email(email));
        } catch (IllegalArgumentException invalidEmail) {
            user = Optional.empty();
        }
        String hash = user.map(User::passwordHash).orElse(dummyHash);
        boolean matches = passwordHasher.matches(rawPassword, hash);
        if (user.isEmpty() || !matches) {
            throw new InvalidCredentials();
        }
        return tokenIssuer.issue(user.get());
    }

    public User profile(UUID userId) {
        return users.findById(userId).orElseThrow(UserNotFound::new);
    }
}
