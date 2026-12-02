package com.outpick.domain.place.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
public record AdminPriceUpdateRequest(@Size(max=160) String ticketName,@NotNull @PositiveOrZero Integer amountKrw,
    boolean freeOfCharge,@NotBlank @Size(max=30) String sourceKind,@NotBlank @Size(max=1000) String sourceUrl,@NotNull LocalDateTime checkedAt,
    LocalDate validFrom,LocalDate validUntil) {}
