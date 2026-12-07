-- Recover licensed photos using matching TourAPI IDs or geographically matched beach candidates.
INSERT INTO place_representative_image (place_id,url,attribution,source_url,license_type,verified_at)
WITH photos (facility, content_id, url, license_type, reviewed_candidate_id) AS (
    SELECT '금곡해수욕장', '1916699', 'https://tong.visitkorea.or.kr/cms/resource/10/2516110_image2_1.jpg', 'Type3', NULL
    UNION ALL SELECT '사천진해변(사천뒷불해수욕장)', '585526', 'https://tong.visitkorea.or.kr/cms/resource_photo/65/4118565_image2_1.jpg', 'Type1', NULL
    UNION ALL SELECT '왕산해수욕장', '129256', 'https://tong.visitkorea.or.kr/cms/resource/98/3481098_image2_1.jpg', 'Type3', 'beach:인천시중구:왕산'
    UNION ALL SELECT '원산도해수욕장', '2750957', 'https://tong.visitkorea.or.kr/cms/resource_photo/19/3542719_image2_1.jpg', 'Type1', NULL
    UNION ALL SELECT '을왕리해수욕장', '128767', 'https://tong.visitkorea.or.kr/cms/resource/78/3518478_image2_1.jpg', 'Type1', 'beach:인천시중구:을왕리'
    UNION ALL SELECT '지리해수욕장', '129544', 'https://tong.visitkorea.or.kr/cms/resource/01/3591601_image2_1.jpg', 'Type1', NULL
    UNION ALL SELECT '하나개해수욕장', '129254', 'https://tong.visitkorea.or.kr/cms/resource/54/3498254_image2_1.jpg', 'Type1', 'beach:인천시중구:하나개'
    UNION ALL SELECT '내장산 워터파크', '2738691', 'https://tong.visitkorea.or.kr/cms/resource/34/2740834_image2_1.png', 'Type3', NULL
    UNION ALL SELECT '디오션리조트 워터파크', '587699', 'https://tong.visitkorea.or.kr/cms/resource/46/2605246_image2_1.bmp', 'Type3', NULL
    UNION ALL SELECT '강촌레일파크(김유정레일바이크)', '1947118', 'https://tong.visitkorea.or.kr/cms/resource_photo/33/4132033_image2_1.jpg', 'Type1', NULL
    UNION ALL SELECT '제주레일바이크', '2705373', 'https://tong.visitkorea.or.kr/cms/resource_photo/87/3098287_image2_1.JPG', 'Type1', NULL
    UNION ALL SELECT '비발디파크 스키장', '131301', 'https://tong.visitkorea.or.kr/cms/resource/70/2779470_image2_1.jpg', 'Type3', NULL
    UNION ALL SELECT '대천해수욕장', '127866', 'https://tong.visitkorea.or.kr/cms/resource/66/3513866_image2_1.jpg', 'Type1', 'beach:충청남도보령시:대천'
    UNION ALL SELECT '만리포해수욕장', '125842', 'https://tong.visitkorea.or.kr/cms/resource/35/2653435_image2_1.jpg', 'Type3', 'beach:충청남도태안군:만리포'
    UNION ALL SELECT '목동아이스링크(실내)', '130978', 'https://tong.visitkorea.or.kr/cms/resource/06/3486306_image2_1.jpg', 'Type3', NULL
    UNION ALL SELECT '블랙아이스링크장', '2765498', 'https://tong.visitkorea.or.kr/cms/resource/15/2766315_image2_1.jpg', 'Type3', NULL
    UNION ALL SELECT '의정부실내빙상장', '452707', 'https://tong.visitkorea.or.kr/cms/resource/63/3500263_image2_1.jpeg', 'Type3', NULL
    UNION ALL SELECT '동산해수욕장', '2710838', 'https://tong.visitkorea.or.kr/cms/resource/70/3351770_image2_1.JPG', 'Type3', 'beach:강원도양양군:동산'
    UNION ALL SELECT '사촌해수욕장', '127779', 'https://tong.visitkorea.or.kr/cms/resource/36/2486336_image2_1.jpg', 'Type3', 'beach:경상남도남해군:사촌'
    UNION ALL SELECT '표선해수욕장', '128794', 'https://tong.visitkorea.or.kr/cms/resource/01/3034601_image2_1.jpg', 'Type3', 'beach:제주특별자치도서귀포시:표선'
    UNION ALL SELECT '금능해수욕장', '591866', 'https://tong.visitkorea.or.kr/cms/resource_photo/15/3515415_image2_1.jpg', 'Type1', 'beach:제주특별자치도제주시:금능'
    UNION ALL SELECT '꽃지해수욕장', '126695', 'https://tong.visitkorea.or.kr/cms/resource/23/3498123_image2_1.jpg', 'Type1', 'beach:충청남도태안군:꽃지'
    UNION ALL SELECT '안면해수욕장', '128905', 'https://tong.visitkorea.or.kr/cms/resource/17/3493617_image2_1.jpg', 'Type3', 'beach:충청남도태안군:안면'
)
SELECT p.place_id, selected.url, CONCAT('한국관광공사 TourAPI 제공 · ',p.name),
       'https://www.data.go.kr/data/15101578/openapi.do', selected.license_type, '2026-12-02 00:00:00'
FROM photos selected JOIN place p ON p.name=selected.facility
WHERE (
    EXISTS (SELECT 1 FROM source_record s WHERE s.place_id=p.place_id AND s.type='TOUR_API'
            AND s.origin_id=selected.content_id)
    OR EXISTS (SELECT 1 FROM place_import_candidate c WHERE c.place_id=p.place_id AND (c.content_id=selected.content_id OR c.candidate_id=selected.reviewed_candidate_id))
)
AND NOT EXISTS (SELECT 1 FROM place_representative_image existing WHERE existing.place_id=p.place_id);
