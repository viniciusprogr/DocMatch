package com.smarthealth.user.application.usecase;

import com.smarthealth.user.application.port.HistoryRepository;
import com.smarthealth.user.application.port.PreferencesRepository;
import com.smarthealth.user.application.port.UserExceptions.UserNotFound;
import com.smarthealth.user.application.port.UserRepository;
import com.smarthealth.user.domain.entity.HistoryEntry;
import com.smarthealth.user.domain.entity.Preferences;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Preferências e histórico de recomendações. */
public class ProfileUseCases {

    private final UserRepository users;
    private final PreferencesRepository preferences;
    private final HistoryRepository history;

    public ProfileUseCases(UserRepository users, PreferencesRepository preferences, HistoryRepository history) {
        this.users = users;
        this.preferences = preferences;
        this.history = history;
    }

    public Preferences getPreferences(UUID userId) {
        ensureUserExists(userId);
        return preferences.findByUserId(userId).orElseGet(() -> Preferences.defaults(userId));
    }

    public Preferences updatePreferences(UUID userId, String favoriteSpecialty, int searchRadiusMeters) {
        ensureUserExists(userId);
        return preferences.upsert(new Preferences(userId, favoriteSpecialty, searchRadiusMeters));
    }

    /**
     * Registra uma solicitação. Um {@code userId} inexistente é gravado como anônimo
     * (user_id nulo), preservando o registro sem violar a chave estrangeira.
     */
    public HistoryEntry recordHistory(UUID userId, String requestType, String rawQuery, BigDecimal latitude, BigDecimal longitude) {
        UUID owner = userId != null && users.findById(userId).isPresent() ? userId : null;
        return history.save(new HistoryEntry(null, owner, requestType, rawQuery, latitude, longitude, null));
    }

    public HistoryPage getHistory(UUID userId, int page, int size) {
        ensureUserExists(userId);
        return new HistoryPage(history.findByUserId(userId, page, size), history.countByUserId(userId), page, size);
    }

    private void ensureUserExists(UUID userId) {
        if (users.findById(userId).isEmpty()) {
            throw new UserNotFound();
        }
    }

    public record HistoryPage(List<HistoryEntry> items, long totalItems, int page, int size) {
    }
}
