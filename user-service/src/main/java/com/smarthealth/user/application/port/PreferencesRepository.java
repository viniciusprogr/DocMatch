package com.smarthealth.user.application.port;

import com.smarthealth.user.domain.entity.Preferences;

import java.util.Optional;
import java.util.UUID;

public interface PreferencesRepository {

    Optional<Preferences> findByUserId(UUID userId);

    /** Cria ou atualiza o registro único de preferências do usuário. */
    Preferences upsert(Preferences preferences);
}
