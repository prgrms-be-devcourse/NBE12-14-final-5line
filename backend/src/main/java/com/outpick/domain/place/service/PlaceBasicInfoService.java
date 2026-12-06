package com.outpick.domain.place.service;

import com.outpick.domain.place.dto.PlaceBasicChangeEvidence;
import com.outpick.domain.place.entity.Place;
import com.outpick.domain.place.entity.PlacePublishStatus;
import com.outpick.domain.place.entity.SourceRecord;
import com.outpick.domain.place.exception.PlaceErrorCode;
import com.outpick.domain.place.repository.SourceRecordRepository;
import com.outpick.global.error.BusinessException;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PlaceBasicInfoService {
    private final SourceRecordRepository sources;
    private final Clock placeClock;

    /** 호출 트랜잭션이 잠근 장소에서 변경 항목을 확인하고 새 출처와 함께 저장한다. */
    public void update(Place place, long memberId, String name, String address, String description,
                       PlaceBasicChangeEvidence evidence) {
        if (place.getPublishStatus() == PlacePublishStatus.PUBLISHED) {
            var fields = new ArrayList<String>(2);
            if (!Objects.equals(place.getAddress(), address)) fields.add("address");
            if (!Objects.equals(place.getName(), name)) fields.add("name");
            if (!fields.isEmpty()) {
                if (evidence == null || evidence.url() == null || evidence.url().length() > 100
                        || !isOfficialUrl(evidence.url()) || evidence.verifiedOn() == null
                        || evidence.verifiedOn().getYear() < 1000
                        || evidence.verifiedOn().isAfter(LocalDate.now(placeClock))) {
                    throw new BusinessException(PlaceErrorCode.PLACE_BASIC_CHANGE_EVIDENCE_REQUIRED.getErrorCode());
                }
                sources.save(SourceRecord.builder().place(place).type("OFFICIAL").url(evidence.url())
                        .verifiedFields(String.join(",", fields)).verifiedAt(evidence.verifiedOn().atStartOfDay())
                        .verifierId(memberId).build());
            }
        }
        place.updateBasicInfo(name, description, address);
    }

    static boolean isOfficialUrl(String url) {
        try {
            var uri = URI.create(url);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (IllegalArgumentException invalidUrl) {
            return false;
        }
    }
}
