package com.smarthealth.user.application.dto;

import com.smarthealth.user.application.usecase.ProfileUseCases.HistoryPage;
import com.smarthealth.user.domain.entity.HistoryEntry;
import com.smarthealth.user.domain.entity.Preferences;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class ProfileDtos {

    private ProfileDtos() {
    }

    public record PreferencesRequest(
            @Schema(example = "CARDIOLOGY") @Size(max = 50) @Pattern(regexp = "[A-Za-z_]*") String favoriteSpecialty,
            @Schema(example = "5000") @NotNull @Min(100) @Max(50000) Integer searchRadiusMeters
    ) {
    }

    public record PreferencesResponse(String favoriteSpecialty, int searchRadiusMeters) {
        public static PreferencesResponse from(Preferences p) {
            return new PreferencesResponse(p.favoriteSpecialty(), p.searchRadiusMeters());
        }
    }

    /** Registro enviado pelo AI Service (endpoint interno). */
    public record HistoryRecordRequest(
            UUID userId,
            @NotBlank @Size(max = 20) String requestType,
            @NotBlank @Size(max = 500) String rawQuery,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude
    ) {
    }

    public record HistoryItem(UUID id, String requestType, String rawQuery, BigDecimal latitude, BigDecimal longitude,
                              OffsetDateTime createdAt) {
        public static HistoryItem from(HistoryEntry e) {
            return new HistoryItem(e.id(), e.requestType(), e.rawQuery(), e.latitude(), e.longitude(), e.createdAt());
        }
    }

    public record HistoryPageResponse(List<HistoryItem> items, long totalItems, int page, int size) {
        public static HistoryPageResponse from(HistoryPage page) {
            return new HistoryPageResponse(page.items().stream().map(HistoryItem::from).toList(), page.totalItems(),
                    page.page(), page.size());
        }
    }
}
