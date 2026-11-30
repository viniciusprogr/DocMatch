package com.smarthealth.user.infrastructure.persistence;

import com.smarthealth.user.domain.entity.HistoryEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "recommendation_history")
public class HistoryJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "request_type", nullable = false, length = 20)
    private String requestType;

    @Column(name = "raw_query", nullable = false, columnDefinition = "TEXT")
    private String rawQuery;

    @Column(nullable = false, precision = 10, scale = 8)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 11, scale = 8)
    private BigDecimal longitude;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    protected HistoryJpaEntity() {
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }

    static HistoryJpaEntity from(HistoryEntry entry) {
        HistoryJpaEntity entity = new HistoryJpaEntity();
        entity.userId = entry.userId();
        entity.requestType = entry.requestType();
        entity.rawQuery = entry.rawQuery();
        entity.latitude = entry.latitude();
        entity.longitude = entry.longitude();
        return entity;
    }

    HistoryEntry toDomain() {
        return new HistoryEntry(id, userId, requestType, rawQuery, latitude, longitude, createdAt);
    }
}
