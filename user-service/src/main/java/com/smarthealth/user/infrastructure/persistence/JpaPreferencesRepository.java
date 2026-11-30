package com.smarthealth.user.infrastructure.persistence;

import com.smarthealth.user.application.port.PreferencesRepository;
import com.smarthealth.user.domain.entity.Preferences;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class JpaPreferencesRepository implements PreferencesRepository {

    private final SpringDataPreferencesRepository repository;

    JpaPreferencesRepository(SpringDataPreferencesRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Preferences> findByUserId(UUID userId) {
        return repository.findByUserId(userId).map(PreferencesJpaEntity::toDomain);
    }

    @Override
    @Transactional
    public Preferences upsert(Preferences preferences) {
        PreferencesJpaEntity entity = repository.findByUserId(preferences.userId())
                .orElseGet(() -> new PreferencesJpaEntity(preferences.userId()));
        entity.apply(preferences);
        return repository.saveAndFlush(entity).toDomain();
    }
}
