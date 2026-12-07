package com.outpick.domain.place.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminOperatingChangePageResponse(List<Item> items, int page, int size, long totalElements, DailyReview dailyReview) {
    public AdminOperatingChangePageResponse {
        items = List.copyOf(items);
    }

    public record DailyReview(long approvedFields, long reviewedPlaces) {}

    public record Item(long placeId, String placeName, String homepage, List<Candidate> candidates) {
        public Item {
            candidates = List.copyOf(candidates);
        }
    }

    public record Candidate(long candidateId, String field, String previousValue, String newValue,
                            String previousSourceUrl, String newSourceUrl, LocalDateTime detectedAt) {}
}
