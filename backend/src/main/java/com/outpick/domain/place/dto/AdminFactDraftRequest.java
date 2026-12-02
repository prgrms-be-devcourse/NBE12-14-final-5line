package com.outpick.domain.place.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record AdminFactDraftRequest(
        @NotBlank @Size(max=80) String fieldKey,
        @NotBlank @Size(max=65536) String valueJson,
        @NotBlank @Size(max=30) String sourceKind,
        @NotBlank @Size(max=1000) String sourceUrl,
        @NotNull LocalDateTime checkedAt,
        LocalDate validFrom,
        LocalDate validUntil) {}
