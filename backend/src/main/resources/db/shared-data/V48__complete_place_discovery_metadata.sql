-- 탐색용 추천 계절입니다. 실제 영업일 또는 개장 여부를 의미하지 않습니다.
-- 이미 검수하여 입력한 계절과 환경은 보존합니다.
INSERT INTO place_activity_season (place_activity_id, season)
SELECT pa.place_activity_id, CASE WHEN t.name = '해수욕장' THEN 'SUMMER' ELSE 'WINTER' END
FROM place_activity pa
JOIN activity_type t ON t.activity_type_id = pa.activity_type_id
JOIN place p ON p.place_id = pa.place_id
WHERE p.publish_status = 1 AND t.name IN ('해수욕장', '스키', '눈썰매')
  AND NOT EXISTS (SELECT 1 FROM place_activity_season existing
                  WHERE existing.place_activity_id = pa.place_activity_id);

UPDATE place_activity pa
JOIN activity_type t ON t.activity_type_id = pa.activity_type_id
JOIN place p ON p.place_id = pa.place_id
SET pa.environment_type = 'OUTDOOR'
WHERE p.publish_status = 1 AND t.name = '해수욕장'
  AND (pa.environment_type IS NULL OR TRIM(pa.environment_type) = '');

-- 수집 원본의 시설 ID, 이미지 ID 및 공공누리 유형이 일치하는 사진만 사용합니다.
INSERT INTO place_representative_image (place_id, url, attribution, source_url, license_type, verified_at)
SELECT ranked.place_id, ranked.url, CONCAT('한국관광공사 TourAPI 제공 · ', ranked.name),
       'https://www.data.go.kr/data/15101578/openapi.do', 'Type1', NOW()
FROM (
    SELECT p.place_id, p.name, photo.url,
           ROW_NUMBER() OVER (PARTITION BY p.place_id ORDER BY c.candidate_id, photo.position) AS priority
    FROM place_import_candidate c
    JOIN place p ON p.place_id = c.place_id
    JOIN tour_api_import imported ON imported.place_id = p.place_id AND imported.content_id = c.content_id
    JOIN JSON_TABLE(c.raw_evidence, '$.apiSource.images[*]' COLUMNS (
        position FOR ORDINALITY,
        content_id VARCHAR(50) PATH '$.contentid',
        url VARCHAR(1000) PATH '$.originimgurl',
        license VARCHAR(10) PATH '$.cpyrhtDivCd'
    )) AS photo ON photo.content_id = imported.content_id
    WHERE p.publish_status = 1
      AND JSON_UNQUOTE(JSON_EXTRACT(c.raw_evidence, '$.apiMatchStatus')) = 'MATCHED'
      AND photo.license = 'Type1'
      AND photo.url REGEXP '^https://tong[.]visitkorea[.]or[.]kr/cms/resource/[A-Za-z0-9_./-]+$'
      AND NOT EXISTS (SELECT 1 FROM place_representative_image existing WHERE existing.place_id = p.place_id)
) AS ranked
WHERE ranked.priority = 1;
