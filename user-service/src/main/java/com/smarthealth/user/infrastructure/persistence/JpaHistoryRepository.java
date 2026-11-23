package com.smarthealth.user.infrastructure.persistence;

import com.smarthealth.user.application.port.HistoryRepository;
import com.smarthealth.user.domain.entity.HistoryEntry;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class JpaHistoryRepository implements HistoryRepository {

    private final SpringDataHistoryRepository repository;

    JpaHistoryRepository(SpringDataHistoryRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public HistoryEntry save(HistoryEntry entry) {
        return repository.saveAndFlush(HistoryJpaEntity.from(entry)).toDomain();
    }

    @Override
    public List<HistoryEntry> findByUserId(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return repository.findByUserId(userId, pageable).stream().map(HistoryJpaEntity::toDomain).toList();
    }

    @Override
    public long countByUserId(UUID userId) {
        return repository.countByUserId(userId);
    }
}
