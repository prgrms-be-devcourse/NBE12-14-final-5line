package com.outpick.domain.notification.controller;

import com.outpick.domain.member.security.MemberPrincipal;
import com.outpick.domain.notification.service.NotificationStreamService;
import com.outpick.domain.notification.service.NotificationStreamService.Channel;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

final class NotificationStreamResponse {
    private NotificationStreamResponse() {
    }

    static ResponseEntity<SseEmitter> open(NotificationStreamService streams, Channel channel,
                                           MemberPrincipal principal, HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Accel-Buffering", "no")
                .body(streams.open(channel, principal, lastNotificationId(request)));
    }

    private static Long lastNotificationId(HttpServletRequest request) {
        var value = request.getHeader("Last-Event-ID");
        if (value == null) {
            value = request.getParameter("afterId");
        }
        if (value == null) {
            return null;
        }
        if (value.matches("[0-9]{1,19}")) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "유효하지 않은 마지막 알림 ID입니다.", exception);
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "유효하지 않은 마지막 알림 ID입니다.");
    }
}
