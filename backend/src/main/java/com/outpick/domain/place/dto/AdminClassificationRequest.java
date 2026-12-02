package com.outpick.domain.place.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record AdminClassificationRequest(@NotNull @Positive Long regionId,
        @NotNull @Size(max=50) List<@NotNull @Valid Activity> activities) {
    public record Activity(@NotNull @Positive Long placeActivityId, @Pattern(regexp="INDOOR|OUTDOOR|BOTH") String environmentType,
                           @NotNull @Size(max=4) List<@NotNull @Pattern(regexp="SPRING|SUMMER|AUTUMN|WINTER") String> seasons) {}
}
