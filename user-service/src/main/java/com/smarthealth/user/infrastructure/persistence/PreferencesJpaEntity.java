package com.smarthealth.user.infrastructure.persistence;

import com.smarthealth.user.domain.entity.Preferences;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "preferences")
public class PreferencesJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", unique = true)
    private UUID userId;

    @Column(name = "favorite_specialty", length = 50)
    private String favoriteSpecialty;

    @Column(name = "search_radius_meters")
    private Integer searchRadiusMeters;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    protected PreferencesJpaEntity() {
    }

    PreferencesJpaEntity(UUID userId) {
        this.userId = userId;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }

    void apply(Preferences preferences) {
        this.favoriteSpecialty = preferences.favoriteSpecialty();
        this.searchRadiusMeters = preferences.searchRadiusMeters();
    }

    Preferences toDomain() {
        return new Preferences(userId, favoriteSpecialty,
                searchRadiusMeters == null ? Preferences.DEFAULT_RADIUS_METERS : searchRadiusMeters);
    }
}
