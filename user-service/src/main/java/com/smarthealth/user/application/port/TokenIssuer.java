package com.smarthealth.user.application.port;

import com.smarthealth.user.domain.entity.User;

public interface TokenIssuer {

    IssuedToken issue(User user);

    record IssuedToken(String value, long expiresInSeconds) {
    }
}
