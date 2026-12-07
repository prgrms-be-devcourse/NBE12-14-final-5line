package com.outpick.domain.place.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
public record AdminOperatingChangeResolutionRequest(@NotNull Decision decision,@Size(max=500) String reason,
        @Size(max=1000) String officialSourceUrl,LocalDateTime checkedAt,Boolean officialEvidenceConfirmed) {
    public enum Decision { APPROVED, REJECTED }
    @AssertTrue(message="승인에는 공식 출처 URL·확인 시각·직접 대조 확인이 필요합니다.")
    public boolean isApprovalEvidenceValid(){return decision!=Decision.APPROVED||(Boolean.TRUE.equals(officialEvidenceConfirmed)&&checkedAt!=null&&officialSourceUrl!=null&&!officialSourceUrl.isBlank());}
}
