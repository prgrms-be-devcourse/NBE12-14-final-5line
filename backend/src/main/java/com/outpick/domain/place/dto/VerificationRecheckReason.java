package com.outpick.domain.place.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class VerificationRecheckReason {
    private VerificationRecheckReason() {}

    public static String describe(LocalDateTime at, LocalDateTime dueAt, LocalDate validUntil) {
        if (at == null) return null;
        boolean due = dueAt != null && !dueAt.isAfter(at);
        boolean ended = validUntil != null && validUntil.isBefore(at.toLocalDate());
        if (ended && due) return "적용 기간 종료 · 재확인 기한 경과";
        return ended ? "적용 기간 종료" : "재확인 기한 경과";
    }
}
