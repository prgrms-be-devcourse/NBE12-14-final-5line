package com.outpick.domain.notification.controller;

import com.outpick.domain.member.security.MemberPrincipal;
import com.outpick.domain.notification.dto.AdminNotificationPageResponse;
import com.outpick.domain.notification.dto.NotificationBulkReadResponse;
import com.outpick.domain.notification.dto.NotificationReadResponse;
import com.outpick.domain.notification.dto.NotificationUnreadStatusResponse;
import com.outpick.domain.notification.service.AdminNotificationInboxService;
import com.outpick.domain.notification.service.NotificationStreamService;
import com.outpick.domain.notification.service.NotificationStreamService.Channel;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/admin/notifications")
@RequiredArgsConstructor
public class AdminNotificationController {
    private final AdminNotificationInboxService inbox;
    private final NotificationStreamService streams;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> openStream(@AuthenticationPrincipal MemberPrincipal principal,
                                                HttpServletRequest request) {
        return NotificationStreamResponse.open(streams, Channel.ADMIN, principal, request);
    }

    @GetMapping
    public AdminNotificationPageResponse list(@AuthenticationPrincipal MemberPrincipal principal,
                                              @RequestParam(defaultValue = "false") boolean unreadOnly,
                                              @RequestParam(required = false) @Positive Long beforeId,
                                              @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return inbox.list(principal.memberId(), unreadOnly, beforeId, size);
    }

    @GetMapping("/unread-status")
    public NotificationUnreadStatusResponse unreadStatus(@AuthenticationPrincipal MemberPrincipal principal) {
        return inbox.unreadStatus(principal.memberId());
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationReadResponse markRead(@AuthenticationPrincipal MemberPrincipal principal,
                                             @PathVariable @Positive long notificationId) {
        return inbox.markRead(principal.memberId(), notificationId);
    }

    @PatchMapping("/read-all")
    public NotificationBulkReadResponse markAllRead(@AuthenticationPrincipal MemberPrincipal principal) {
        return inbox.markAllRead(principal.memberId());
    }

    @GetMapping("/work-counts")
    public AdminNotificationInboxService.WorkCounts workCounts(@AuthenticationPrincipal MemberPrincipal principal) {
        return inbox.workCounts(principal.memberId());
    }
}
