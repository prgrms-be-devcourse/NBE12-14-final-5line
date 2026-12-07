package com.outpick.domain.place.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PlaceReportResolutionRequest(@NotNull Result result, @NotBlank @Size(max = 2000) String reason,
                                           @Valid Changes changes, PlaceBasicChangeEvidence evidence,
                                           @Valid PriceChange priceChange, @Valid FactChange factChange) {
    public enum Result { APPROVED, REJECTED }

    public PlaceReportResolutionRequest {
        reason = reason == null ? null : reason.strip();
    }

    @Schema(hidden = true)
    @AssertTrue(message = "반영할 기본 정보, 요금 또는 상세 정보 중 한 종류를 선택해 주세요. 반려 시에는 변경값을 보낼 수 없습니다.")
    public boolean isChangesValid() {
        if (result == null) return true;
        int targets = (changes == null ? 0 : 1) + (priceChange == null ? 0 : 1) + (factChange == null ? 0 : 1);
        if (result == Result.REJECTED) return targets == 0 && evidence == null;
        return targets == 1 && (changes == null ? evidence == null
                : changes.name() != null || changes.address() != null || changes.description() != null);
    }

    public record PriceChange(@Positive long id, @NotBlank @Size(max = 64) String revision,
                              @NotNull @Valid AdminPriceUpdateRequest update) {}

    public record FactChange(@Positive long id, @NotBlank @Size(max = 64) String revision,
                             @NotNull @Valid AdminFactDraftRequest update) {}

    public record Changes(@Size(min = 1, max = 50) String name, @Size(min = 1, max = 100) String address,
                          @Size(max = 2000) String description) {
        public Changes {
            name = name == null ? null : name.strip();
            address = address == null ? null : address.strip();
            description = description == null ? null : description.strip();
        }
    }
}
