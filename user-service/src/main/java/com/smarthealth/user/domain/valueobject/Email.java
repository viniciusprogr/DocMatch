package com.smarthealth.user.domain.valueobject;

import java.util.Locale;
import java.util.regex.Pattern;

/** E-mail normalizado (minúsculas, sem espaços) para garantir unicidade. */
public record Email(String value) {

    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    public static final int MAX_LENGTH = 150;

    public Email {
        if (value == null) {
            throw new IllegalArgumentException("E-mail é obrigatório");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("E-mail inválido");
        }
    }
}
