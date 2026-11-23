package com.smarthealth.user.application.port;

import com.smarthealth.user.domain.entity.HistoryEntry;

import java.util.List;
import java.util.UUID;

public interface HistoryRepository {

    HistoryEntry save(HistoryEntry entry);

    /** Histórico do usuário, mais recente primeiro. */
    List<HistoryEntry> findByUserId(UUID userId, int page, int size);

    long countByUserId(UUID userId);
}
