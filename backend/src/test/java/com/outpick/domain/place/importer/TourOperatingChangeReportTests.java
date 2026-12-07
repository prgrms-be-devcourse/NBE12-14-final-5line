package com.outpick.domain.place.importer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class TourOperatingChangeReportTests {
    @Test
    @DisplayName("두 재현 표본에서 변경 장소와 항목을 정확히 찾고 대조 대상 수를 기록한다")
    void measuresReviewScreeningOnTwoFixedSamples() throws Exception {
        var expected = Map.of(
                "A", Map.of(8502L, List.of("operatingHours"), 8505L, List.of("feeInfo"),
                        8507L, List.of("booking", "restriction")),
                "B", Map.of(8511L, List.of("feeInfo"), 8514L, List.of("operatingHours"),
                        8516L, List.of("booking", "restriction")));
        var sampleRows = Objects.requireNonNull(getClass().getResourceAsStream("/outpick-review-sample.csv"));
        try (var csv = new BufferedReader(new InputStreamReader(sampleRows, StandardCharsets.UTF_8))) {
            var samples = csv.lines().skip(1).map(line -> line.split(",", -1)).toList();
            for (String sample : List.of("A", "B")) {
                var baseline = new ArrayList<TourOperatingChangeReport.Baseline>();
                var responses = new java.util.HashMap<String, String>();
                for (var row : samples) {
                    if (!sample.equals(row[0])) continue;
                    String id = row[1];
                    baseline.add(new TourOperatingChangeReport.Baseline(Long.parseLong(id), "테스트 장소 " + id,
                            "https://example.org/previous",
                            new TourOperatingSnapshot(id, row[2], null, null, null, row[4], row[6], row[8])));
                    responses.put(id, response(id, Map.of("usetimeleports", row[3], "usefeeleports", row[5],
                            "reservation", row[7], "expagerange", row[9])));
                }

                var client = new TourApiOperatingClient(id -> Objects.requireNonNull(responses.get(id)));
                long started = System.nanoTime();
                var result = new TourOperatingChangeReport().compare(baseline, client, 0);
                long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
                assertThat(result.requested()).isEqualTo(8);
                assertThat(result.unchanged()).isEqualTo(5);
                assertThat(result.issues()).isEmpty();
                assertThat(result.candidates()).hasSize(expected.get(sample).size());
                for (var candidate : result.candidates()) {
                    assertThat(candidate.changes()).extracting(TourOperatingChangeReport.FieldChange::field)
                            .containsExactlyElementsOf(expected.get(sample).get(candidate.placeId()));
                    System.out.printf("%s · 장소 %d · %s%n", sample, candidate.placeId(), candidate.changes());
                }
                System.out.printf("%s · 수집 %d곳 · 검수 후보 %d곳 · 제외된 미변경 %d곳 · 고정 응답 처리 %dms%n",
                        sample, result.requested(), result.candidates().size(), result.unchanged(), elapsedMs);
            }
        }
    }

    @Test
    @DisplayName("값이 바뀐 항목만 이전 값과 출처와 함께 보고하고 빈 값과 요청 실패를 따로 기록한다")
    void reportsFieldChangesAndSeparatesMissingAndFailedResponses() {
        var client = new TourApiOperatingClient(id -> switch (id) {
            case "1" -> response(id, Map.of("usetimeleports", "10:00~18:00", "infocenterleports", "02-123"));
            case "2" -> response(id, Map.of("usetimeleports", "09:00~18:00", "restdateleports", "매주<br>월요일",
                    "infocenterleports", "02-123"));
            case "3" -> response(id, Map.of());
            default -> throw new TourApiException(TourApiException.Reason.REQUEST_FAILED);
        });

        var report = new TourOperatingChangeReport().compare(
                List.of(baseline(1), baseline(2), baseline(3), baseline(4)), client, 0);
        assertThat(report.requested()).isEqualTo(4);
        assertThat(report.unchanged()).isEqualTo(1);
        assertThat(report.noData()).isEqualTo(1);
        assertThat(report.failed()).isEqualTo(1);
        assertThat(report.candidates()).singleElement().satisfies(candidate -> {
            assertThat(candidate.placeId()).isEqualTo(1);
            assertThat(candidate.previousSourceUrl()).isEqualTo("https://example.com/previous");
            assertThat(candidate.newSourceUrl()).isEqualTo("https://www.data.go.kr/data/15101578/openapi.do");
            assertThat(candidate.changes()).containsExactly(
                    new TourOperatingChangeReport.FieldChange("operatingHours", "09:00~18:00", "10:00~18:00"));
        });
        assertThat(report.issues()).extracting(TourOperatingChangeReport.Issue::reason)
                .containsExactly("MISSING_FIELDS", "NO_DATA", "REQUEST_FAILED");
        assertThat(report.issues().getFirst().fields()).containsExactly("restDays");
    }

    @Test
    @DisplayName("개장 기간이 응답에서 빠져도 기존 값을 유지하고 새 이용요금만 변경 후보에 넣는다")
    void reportsNewFeeWithoutTreatingMissingOpeningPeriodAsDeletion() {
        var baseline = new TourOperatingChangeReport.Baseline(1, "장소", "https://example.com/previous",
                new TourOperatingSnapshot("1", null, null, null, "12월~2월", null));
        var client = new TourApiOperatingClient(id -> response(id, Map.of("usefeeleports", "성인 60,000원")));

        var report = new TourOperatingChangeReport().compare(List.of(baseline), client, 0);

        assertThat(report.candidates()).singleElement().satisfies(candidate -> assertThat(candidate.changes())
                .containsExactly(new TourOperatingChangeReport.FieldChange("feeInfo", null, "성인 60,000원")));
        assertThat(report.issues()).singleElement().satisfies(issue -> {
            assertThat(issue.reason()).isEqualTo("MISSING_FIELDS");
            assertThat(issue.fields()).containsExactly("openingPeriod");
        });
    }

    @Test
    @DisplayName("요청 제한을 받으면 후속 호출을 멈추고 마지막 완료 장소를 기록한다")
    void stopsOnRateLimitWithoutSkippingTheLimitedPlaceInTheCursor() {
        var calls = new ArrayList<String>();
        var client = new TourApiOperatingClient(id -> {
            calls.add(id);
            if ("2".equals(id)) throw new TourApiException(TourApiException.Reason.RATE_LIMIT);
            return response(id, Map.of("usetimeleports", "10:00~18:00"));
        });
        var report = new TourOperatingChangeReport().compare(List.of(baseline(1), baseline(2), baseline(3)), client, 0);
        assertThat(calls).containsExactly("1", "2");
        assertThat(report.stopped()).isTrue();
        assertThat(report.failed()).isEqualTo(1);
        assertThat(report.lastCompletedPlaceId()).isEqualTo(1);
        assertThat(report.issues()).anyMatch(issue -> issue.placeId() == 2 && issue.reason().equals("RATE_LIMIT"));
    }

    private TourOperatingChangeReport.Baseline baseline(long id) {
        return new TourOperatingChangeReport.Baseline(id, "장소 " + id, "https://example.com/previous",
                new TourOperatingSnapshot(Long.toString(id), "09:00~18:00", "매주 월요일", "02-123"));
    }

    private String response(String id, Map<String, String> fields) {
        var item = new java.util.HashMap<>(fields);
        item.put("contentid", id);
        item.put("contenttypeid", "28");
        return JsonMapper.builder().build().writeValueAsString(Map.of("response", Map.of(
                "header", Map.of("resultCode", "0000"), "body", Map.of("items", Map.of("item", item)))));
    }
}
