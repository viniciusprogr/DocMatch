package com.smarthealth.user.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface SpringDataPreferencesRepository extends JpaRepository<PreferencesJpaEntity, UUID> {

    Optional<PreferencesJpaEntity> findByUserId(UUID userId);
}
