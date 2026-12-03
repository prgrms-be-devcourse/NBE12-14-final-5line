-- Blue One and Gangdong are the same waterpark at Gyeongju Bobul-ro 391.
-- Keep both IDs and all linked records while routing the old detail URL to the canonical place.
INSERT INTO place_duplicate_alias (duplicate_place_id, canonical_place_id, evidence, verified_at)
SELECT duplicate.place_id, canonical.place_id, JSON_OBJECT(
    'reason', '같은 장소의 이전 명칭 블루원',
    'address', '경상북도 경주시 보불로 391',
    'sourceUrl', 'https://access.visitkorea.or.kr/ms/detail.do?cotId=9bbce793-a0f5-4684-b07c-7605f4778006'
), CURRENT_TIMESTAMP
FROM place duplicate
JOIN place_import_candidate c ON c.place_id = duplicate.place_id
    AND c.candidate_id = 'candidate:워터파크:강동워터파크구블루원'
JOIN source_record s ON s.type = 'TOUR_API' AND s.origin_id = '2044527'
JOIN place canonical ON canonical.place_id = s.place_id
WHERE duplicate.name = '강동 워터파크 (구 블루원)'
  AND (duplicate.address IS NULL OR duplicate.address LIKE '%경주시%보불로 391%')
  AND canonical.name = '강동 워터파크' AND canonical.address LIKE '%경주시%보불로 391%'
  AND canonical.publish_status = 1
  AND (SELECT COUNT(DISTINCT sr.place_id) FROM source_record sr
       WHERE sr.type = 'TOUR_API' AND sr.origin_id = '2044527') = 1
  AND NOT EXISTS (SELECT 1 FROM place_duplicate_alias a WHERE a.duplicate_place_id IN (duplicate.place_id, canonical.place_id));

UPDATE place duplicate
JOIN place_duplicate_alias a ON a.duplicate_place_id = duplicate.place_id
JOIN place canonical ON canonical.place_id = a.canonical_place_id
SET duplicate.publish_status = 2, duplicate.version = COALESCE(duplicate.version, 0) + 1
WHERE duplicate.name = '강동 워터파크 (구 블루원)' AND canonical.name = '강동 워터파크'
  AND canonical.publish_status = 1 AND duplicate.publish_status = 1;
