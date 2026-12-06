package com.outpick.domain.place.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.outpick.domain.place.dto.PlaceBasicChangeEvidence;
import com.outpick.domain.place.entity.Place;
import com.outpick.domain.place.entity.PlacePublishStatus;
import com.outpick.domain.place.entity.Region;
import com.outpick.domain.place.entity.SourceRecord;
import com.outpick.domain.place.repository.SourceRecordRepository;
import com.outpick.global.error.BusinessException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

class PlaceBasicInfoServiceTests {
    private final SourceRecordRepository sources = mock(SourceRecordRepository.class);
    private final PlaceBasicInfoService service = new PlaceBasicInfoService(sources,
            Clock.fixed(Instant.parse("2026-12-06T15:00:00Z"), ZoneId.of("Asia/Seoul")));

    @ParameterizedTest
    @CsvSource({
            "https://example.org/guide, 2026-12-08",
            "http://example.org/guide, 2026-12-07",
            "https://user@example.org/guide, 2026-12-07",
            "https:///guide, 2026-12-07",
            "https://example.org/guide, 0999-12-31"
    })
    void rejectsInvalidEvidenceBeforeWriting(String url, LocalDate verifiedOn) {
        var place = place(PlacePublishStatus.PUBLISHED);
        assertThatThrownBy(() -> service.update(place, 5, "새 장소", "새 주소", "새 소개",
                new PlaceBasicChangeEvidence(url, verifiedOn))).isInstanceOf(BusinessException.class);
        assertThat(place.getName()).isEqualTo("장소");
        assertThat(place.getAddress()).isEqualTo("주소");
        verifyNoInteractions(sources);
    }

    @Test
    void recordsOnlyChangedFieldsAndAcceptsTodayInSeoul() {
        var place = place(PlacePublishStatus.PUBLISHED);
        var evidence = new PlaceBasicChangeEvidence("https://example.org/guide", LocalDate.of(2026, 12, 7));
        service.update(place, 5, "새 장소", "주소", "소개", evidence);
        service.update(place, 5, "새 장소", "주소", "새 소개", null);

        var captor = ArgumentCaptor.forClass(SourceRecord.class);
        verify(sources).save(captor.capture());
        var record = captor.getValue();
        assertThat(record.getPlace()).isSameAs(place);
        assertThat(record.getVerifiedFields()).isEqualTo("name");
        assertThat(record.getVerifiedAt()).isEqualTo("2026-12-07T00:00:00");
        assertThat(record.getVerifierId()).isEqualTo(5L);
        assertThat(place.getName()).isEqualTo("새 장소");
        assertThat(place.getIntroduce()).isEqualTo("새 소개");
    }

    @Test
    void preservesDraftEditsWithoutEvidence() {
        var place = place(PlacePublishStatus.DRAFT);
        service.update(place, 5, "새 장소", "새 주소", "새 소개", null);
        assertThat(place.getName()).isEqualTo("새 장소");
        assertThat(place.getAddress()).isEqualTo("새 주소");
        verifyNoInteractions(sources);
    }

    private Place place(PlacePublishStatus status) {
        return Place.builder().region(Region.builder().name("지역").build())
                .name("장소").address("주소").publishStatus(status).build();
    }
}
