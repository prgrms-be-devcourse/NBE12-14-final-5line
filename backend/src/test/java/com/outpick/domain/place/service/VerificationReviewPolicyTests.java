package com.outpick.domain.place.service;

import com.outpick.domain.place.repository.VerificationRecheckStore;
import com.outpick.domain.place.dto.VerificationRecheckReason;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;

class VerificationReviewPolicyTests {
    private final VerificationReviewPolicy policy = new VerificationReviewPolicy(mock(JdbcTemplate.class),
            Clock.fixed(Instant.parse("2026-12-02T00:00:00Z"), ZoneOffset.UTC), mock(VerificationRecheckStore.class));

    @Test @DisplayName("가격과 운영 정보는 30일, 일반 상세 사실은 90일 후 재확인한다")
    void deadlines() {
        assertThat(policy.days("PRICE", null)).isEqualTo(30);
        assertThat(policy.days("FACT", "operatingHours")).isEqualTo(30);
        assertThat(policy.days("FACT", "parking")).isEqualTo(90);
    }

    @Test @DisplayName("재확인 기한 경계와 미래 확인일로는 검증을 승인할 수 없다")
    void staleOrFutureCheck() {
        assertThatThrownBy(() -> policy.requireRecentCheck(LocalDateTime.parse("2026-11-02T00:00:00"), "PRICE", null))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> policy.requireRecentCheck(LocalDateTime.parse("2026-12-03T00:00:00"), "PRICE", null))
                .isInstanceOf(ResponseStatusException.class);
        assertThatCode(() -> policy.requireRecentCheck(LocalDateTime.parse("2026-12-01T00:00:00"), "PRICE", null))
                .doesNotThrowAnyException();
    }

    @Test @DisplayName("종료일은 포함하고 재확인 기한에 도달하면 두 사유를 함께 표시한다")
    void combinesDeadlinesOnlyWhenBothHavePassed() {
        var date = LocalDate.parse("2026-12-02");
        var due = date.atTime(12, 0);
        assertThatCode(() -> policy.requireUnexpiredValidity(date)).doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.requireUnexpiredValidity(date.minusDays(1))).isInstanceOf(ResponseStatusException.class);
        assertThat(VerificationRecheckReason.describe(due, due, date)).isEqualTo("재확인 기한 경과");
        assertThat(VerificationRecheckReason.describe(date.atStartOfDay(), due, date.minusDays(1)))
                .isEqualTo("적용 기간 종료");
        assertThat(VerificationRecheckReason.describe(date.plusDays(1).atStartOfDay(), due, date))
                .isEqualTo("적용 기간 종료 · 재확인 기한 경과");
    }
}
