package com.outpick.domain.notification.service;

import com.outpick.domain.notification.repository.AdminNotificationEmailStore.MailTarget;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class AdminNotificationMailer {
    private final JavaMailSender sender;
    private final String from;
    private final String frontendBaseUrl;

    public AdminNotificationMailer(JavaMailSender sender,
                                    @Value("${app.password-reset.from}") String from,
                                    @Value("${app.password-reset.frontend-base-url}") String frontendBaseUrl) {
        this.sender = sender;
        this.from = from;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    void send(MailTarget target) {
        String title = switch (target.eventType()) {
            case "OPERATING_REVIEW" -> "새 운영 정보 검수 요청";
            case "EVIDENCE_RECHECK" -> "정보 재확인 요청";
            default -> "새 장소 오류 제보";
        };
        String path = switch (target.eventType()) {
            case "OPERATING_REVIEW" -> "/admin/operating-changes/?placeId=";
            case "EVIDENCE_RECHECK" -> "/admin/operating-changes/?recheckId=";
            default -> "/admin/place-reports/?id=";
        };
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(target.email());
        message.setSubject("[OUTPICK] " + title);
        String place = target.placeName() == null ? "" : "\n대상 장소: " + target.placeName();
        String reason = target.recheckReason() == null ? "" : "\n사유: " + target.recheckReason();
        message.setText(title + place + reason + "\n\n관리자 화면에서 확인해 주세요.\n"
                + frontendBaseUrl + path + target.targetId());
        sender.send(message);
    }
}
