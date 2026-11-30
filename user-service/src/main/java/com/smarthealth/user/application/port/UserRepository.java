package com.smarthealth.user.application.port;

import com.smarthealth.user.domain.entity.User;
import com.smarthealth.user.domain.valueobject.Email;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    User save(User user);

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(Email email);

    boolean existsByEmail(Email email);
}
