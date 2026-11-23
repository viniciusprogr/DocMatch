package com.smarthealth.user.infrastructure.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface SpringDataHistoryRepository extends JpaRepository<HistoryJpaEntity, UUID> {

    List<HistoryJpaEntity> findByUserId(UUID userId, Pageable pageable);

    long countByUserId(UUID userId);
}
