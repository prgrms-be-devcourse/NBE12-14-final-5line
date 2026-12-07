package com.outpick.domain.place.dto;

import java.time.LocalDate;

public record PlaceBasicChangeEvidence(String url, LocalDate verifiedOn) {
    public PlaceBasicChangeEvidence {
        url = url == null ? null : url.strip();
    }
}
