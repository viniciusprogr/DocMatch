package com.smarthealth.user.interfaces.rest;

import com.smarthealth.user.application.port.UserExceptions.UserNotFound;

import java.util.UUID;

final class UserIds {

    private UserIds() {
    }

    /** Um X-User-Id malformado é tratado como usuário inexistente. */
    static UUID parse(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new UserNotFound();
        }
    }
}
