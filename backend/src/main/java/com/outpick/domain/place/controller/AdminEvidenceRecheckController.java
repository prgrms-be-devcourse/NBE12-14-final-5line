package com.outpick.domain.place.controller;

import com.outpick.domain.member.entity.MemberRole;
import com.outpick.domain.member.security.MemberPrincipal;
import com.outpick.domain.member.service.MemberService;
import com.outpick.domain.place.dto.VerificationRecheckReason;
import com.outpick.domain.place.repository.VerificationRecheckStore;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/admin/evidence-rechecks")
@RequiredArgsConstructor
public class AdminEvidenceRecheckController {
    private final MemberService members;
    private final VerificationRecheckStore rechecks;
    private final Clock placeClock;

    @GetMapping
    public Page pending(@AuthenticationPrincipal MemberPrincipal principal,
                        @RequestParam(required = false) @Positive Long id,
                        @RequestParam(required = false) @Positive Long beforeId,
                        @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        requireAdmin(principal);
        var now = LocalDateTime.now(placeClock);
        var page = rechecks.pending(id, beforeId, size);
        var items = page.tasks().stream().map(row -> new Item(row,
                VerificationRecheckReason.describe(now, row.reviewDueAt(), row.validUntil()))).toList();
        return new Page(items, page.nextBeforeId());
    }

    @PatchMapping("/{id}/legacy-completion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void completeLegacy(@AuthenticationPrincipal MemberPrincipal principal, @PathVariable @Positive long id) {
        requireAdmin(principal);
        if (!rechecks.closeLegacy(id, LocalDateTime.now(placeClock))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "처리할 기존 운영 안내 재확인 건이 없습니다.");
        }
    }

    private void requireAdmin(MemberPrincipal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (members.findActiveMember(principal.memberId()).getRole() != MemberRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    public record Item(VerificationRecheckStore.Task task, String reason) {}
    public record Page(List<Item> items, Long nextBeforeId) {}
}
