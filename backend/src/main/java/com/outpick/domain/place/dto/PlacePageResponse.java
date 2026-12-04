package com.outpick.domain.place.dto;

import java.util.List;

public record PlacePageResponse(List<PlaceSummaryResponse> items, int page, int size, Long totalElements, boolean hasNext) {
    public PlacePageResponse {
        items = List.copyOf(items);
    }
}
