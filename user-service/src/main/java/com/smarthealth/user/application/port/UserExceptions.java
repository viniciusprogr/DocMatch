package com.smarthealth.user.application.port;

/** Exceções de negócio do User Service. */
public final class UserExceptions {

    private UserExceptions() {
    }

    public static class EmailAlreadyRegistered extends RuntimeException {
        public EmailAlreadyRegistered() {
            super("Já existe uma conta com este e-mail");
        }
    }

    /** Mensagem genérica de propósito: não revela se o e-mail existe. */
    public static class InvalidCredentials extends RuntimeException {
        public InvalidCredentials() {
            super("E-mail ou senha inválidos");
        }
    }

    public static class UserNotFound extends RuntimeException {
        public UserNotFound() {
            super("Usuário não encontrado");
        }
    }
}
