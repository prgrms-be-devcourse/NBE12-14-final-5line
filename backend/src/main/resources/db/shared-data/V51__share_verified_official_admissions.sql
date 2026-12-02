-- 2026-12-02 공식 정상 요금. 장소명과 주소가 고유하게 일치할 때 기록한다.
INSERT INTO place_price (place_id, price_kind, price_basis, ticket_name, age_band, day_type, amount_krw,
    free_of_charge, price_unit, duration_minutes, use_count, passenger_count, source_kind, source_url,
    checked_at, verified_at, verification_status, valid_from, valid_until, additional_conditions, review_due_at, evidence_key)
WITH rates (name, address, source_url, ticket, age_band, day_type, amount, duration, ride_count, passengers,
            valid_from, valid_until, conditions) AS (
    SELECT '목동아이스링크(실내)', '서울특별시 양천구 안양천로 939 (목동)', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일일입장', 'ADULT', 'WEEKDAY', 4000, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT '목동아이스링크(실내)', '서울특별시 양천구 안양천로 939 (목동)', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일일입장', 'ADULT', 'SATURDAY_HOLIDAY', 5200, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT '목동아이스링크(실내)', '서울특별시 양천구 안양천로 939 (목동)', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일일입장', 'YOUTH', 'WEEKDAY', 3500, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT '목동아이스링크(실내)', '서울특별시 양천구 안양천로 939 (목동)', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일일입장', 'YOUTH', 'SATURDAY_HOLIDAY', 4500, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT '목동아이스링크(실내)', '서울특별시 양천구 안양천로 939 (목동)', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일일입장', 'CHILD', 'WEEKDAY', 3000, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT '목동아이스링크(실내)', '서울특별시 양천구 안양천로 939 (목동)', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일일입장', 'CHILD', 'SATURDAY_HOLIDAY', 3900, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT '안양도시공사 빙상장', '경기도 안양시 동안구 평촌대로 389 (비산동)', 'https://www.auc.or.kr/bisan/board/read?boardManagementNo=8&boardNo=32998&menuLevel=2&menuNo=182', '일일입장', 'ADULT', NULL, 3500, NULL, NULL, NULL, '2024-02-01', NULL, '2시간'
    UNION ALL SELECT '안양도시공사 빙상장', '경기도 안양시 동안구 평촌대로 389 (비산동)', 'https://www.auc.or.kr/bisan/board/read?boardManagementNo=8&boardNo=32998&menuLevel=2&menuNo=182', '일일입장', '군인·청소년', NULL, 3000, NULL, NULL, NULL, '2024-02-01', NULL, '2시간'
    UNION ALL SELECT '안양도시공사 빙상장', '경기도 안양시 동안구 평촌대로 389 (비산동)', 'https://www.auc.or.kr/bisan/board/read?boardManagementNo=8&boardNo=32998&menuLevel=2&menuNo=182', '일일입장', 'CHILD', NULL, 2500, NULL, NULL, NULL, '2024-02-01', NULL, '2시간'
    UNION ALL SELECT '안양실내빙상장', '경기도 안양시 동안구 평촌대로 389 (비산동)', 'https://www.auc.or.kr/bisan/board/read?boardManagementNo=8&boardNo=32998&menuLevel=2&menuNo=182', '일일입장', 'ADULT', NULL, 3500, NULL, NULL, NULL, '2024-02-01', NULL, '2시간'
    UNION ALL SELECT '안양실내빙상장', '경기도 안양시 동안구 평촌대로 389 (비산동)', 'https://www.auc.or.kr/bisan/board/read?boardManagementNo=8&boardNo=32998&menuLevel=2&menuNo=182', '일일입장', '군인·청소년', NULL, 3000, NULL, NULL, NULL, '2024-02-01', NULL, '2시간'
    UNION ALL SELECT '안양실내빙상장', '경기도 안양시 동안구 평촌대로 389 (비산동)', 'https://www.auc.or.kr/bisan/board/read?boardManagementNo=8&boardNo=32998&menuLevel=2&menuNo=182', '일일입장', 'CHILD', NULL, 2500, NULL, NULL, NULL, '2024-02-01', NULL, '2시간'
    UNION ALL SELECT '춘천송암레포츠타운빙상장', '강원특별자치도 춘천시 스포츠타운길 113 춘천의암빙상장', 'https://www.cuc.or.kr/iceRink.do', '일일입장', 'ADULT', NULL, 4500, NULL, NULL, NULL, NULL, NULL, '2시간'
    UNION ALL SELECT '춘천송암레포츠타운빙상장', '강원특별자치도 춘천시 스포츠타운길 113 춘천의암빙상장', 'https://www.cuc.or.kr/iceRink.do', '일일입장', '미성년자', NULL, 3500, NULL, NULL, NULL, NULL, NULL, '2시간'
    UNION ALL SELECT '춘천송암스포츠타운 빙상장', '송암동 700-3', 'https://www.cuc.or.kr/iceRink.do', '일일입장', 'ADULT', NULL, 4500, NULL, NULL, NULL, NULL, NULL, '2시간'
    UNION ALL SELECT '춘천송암스포츠타운 빙상장', '송암동 700-3', 'https://www.cuc.or.kr/iceRink.do', '일일입장', '미성년자', NULL, 3500, NULL, NULL, NULL, NULL, NULL, '2시간'
    UNION ALL SELECT '롯데월드 아이스링크', '서울특별시 송파구 올림픽로 240 (잠실동)', 'https://adventure.lotteworld.com/icerink/price/info/single', '일일입장', '일반', 'WEEKDAY', 15000, NULL, NULL, NULL, NULL, '2026-12-31', NULL
    UNION ALL SELECT '롯데월드 아이스링크', '서울특별시 송파구 올림픽로 240 (잠실동)', 'https://adventure.lotteworld.com/icerink/price/info/single', '일일입장', '일반', 'WEEKEND_HOLIDAY', 18000, NULL, NULL, NULL, NULL, '2026-12-31', NULL
    UNION ALL SELECT '롯데월드 아이스링크', '서울특별시 송파구 올림픽로 240 (잠실동)', 'https://adventure.lotteworld.com/icerink/price/info/single', '일일입장', 'CHILD', 'WEEKDAY', 13000, NULL, NULL, NULL, NULL, '2026-12-31', '2026년 기준 2014~2020년생'
    UNION ALL SELECT '롯데월드 아이스링크', '서울특별시 송파구 올림픽로 240 (잠실동)', 'https://adventure.lotteworld.com/icerink/price/info/single', '일일입장', 'CHILD', 'WEEKEND_HOLIDAY', 15000, NULL, NULL, NULL, NULL, '2026-12-31', '2026년 기준 2014~2020년생'
    UNION ALL SELECT '광교복합체육센터(빙상장)', '경기도 수원시 영통구 광교호수로 151 (하동)', 'https://news.suwon.go.kr/_Ext/news/viewPrint.php?reqIdx=202502081840445399', '일일입장', 'ADULT', NULL, 4000, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT '광교복합체육센터(빙상장)', '경기도 수원시 영통구 광교호수로 151 (하동)', 'https://news.suwon.go.kr/_Ext/news/viewPrint.php?reqIdx=202502081840445399', '일일입장', 'YOUTH', NULL, 3300, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT '광교복합체육센터(빙상장)', '경기도 수원시 영통구 광교호수로 151 (하동)', 'https://news.suwon.go.kr/_Ext/news/viewPrint.php?reqIdx=202502081840445399', '일일입장', 'CHILD', NULL, 2800, NULL, NULL, NULL, NULL, NULL, NULL
    UNION ALL SELECT '강화루지(강화씨사이드리조트)', '인천광역시 강화군 길상면 장흥로 217', 'https://ganghwa-resort.co.kr/sub/use/use02.jsp', '루지·케이블카', '단독 탑승', NULL, 19000, NULL, 1, NULL, NULL, NULL, NULL
    UNION ALL SELECT '강화루지(강화씨사이드리조트)', '인천광역시 강화군 길상면 장흥로 217', 'https://ganghwa-resort.co.kr/sub/use/use02.jsp', '루지·케이블카', '단독 탑승', NULL, 31000, NULL, 2, NULL, NULL, NULL, NULL
    UNION ALL SELECT '강화루지(강화씨사이드리조트)', '인천광역시 강화군 길상면 장흥로 217', 'https://ganghwa-resort.co.kr/sub/use/use02.jsp', '루지·케이블카', '단독 탑승', NULL, 38000, NULL, 3, NULL, NULL, NULL, NULL
    UNION ALL SELECT '강화루지(강화씨사이드리조트)', '인천광역시 강화군 길상면 장흥로 217', 'https://ganghwa-resort.co.kr/sub/use/use02.jsp', '루지·케이블카', '단독 탑승', NULL, 50000, NULL, 5, NULL, NULL, NULL, NULL
    UNION ALL SELECT '강화루지(강화씨사이드리조트)', '인천광역시 강화군 길상면 장흥로 217', 'https://ganghwa-resort.co.kr/sub/use/use02.jsp', '루지·케이블카', '어린이 동반 탑승', NULL, 7000, NULL, 1, NULL, NULL, NULL, NULL
    UNION ALL SELECT '강화루지(강화씨사이드리조트)', '인천광역시 강화군 길상면 장흥로 217', 'https://ganghwa-resort.co.kr/sub/use/use02.jsp', '루지·케이블카', '어린이 동반 탑승', NULL, 14000, NULL, 2, NULL, NULL, NULL, NULL
    UNION ALL SELECT '강화루지(강화씨사이드리조트)', '인천광역시 강화군 길상면 장흥로 217', 'https://ganghwa-resort.co.kr/sub/use/use02.jsp', '루지·케이블카', '어린이 동반 탑승', NULL, 21000, NULL, 3, NULL, NULL, NULL, NULL
    UNION ALL SELECT '강화루지(강화씨사이드리조트)', '인천광역시 강화군 길상면 장흥로 217', 'https://ganghwa-resort.co.kr/sub/use/use02.jsp', '루지·케이블카', '어린이 동반 탑승', NULL, 35000, NULL, 5, NULL, NULL, NULL, NULL
    UNION ALL SELECT '경주루지월드', '경상북도 경주시 천북남로 16', 'https://gyeongju-luge.kr/Usagefee', '루지', NULL, NULL, 18000, NULL, 1, NULL, NULL, NULL, NULL
    UNION ALL SELECT '경주루지월드', '경상북도 경주시 천북남로 16', 'https://gyeongju-luge.kr/Usagefee', '루지·리프트', NULL, NULL, 27000, NULL, 2, NULL, NULL, NULL, NULL
    UNION ALL SELECT '경주루지월드', '경상북도 경주시 천북남로 16', 'https://gyeongju-luge.kr/Usagefee', '루지·리프트', NULL, NULL, 33000, NULL, 3, NULL, NULL, NULL, NULL
    UNION ALL SELECT '경주루지월드', '경상북도 경주시 천북남로 16', 'https://gyeongju-luge.kr/Usagefee', '루지·리프트', NULL, NULL, 38000, NULL, 5, NULL, NULL, NULL, NULL
    UNION ALL SELECT '스카이라인 루지 부산', '부산광역시 기장군 기장읍 기장해안로 205', 'https://busan.skylineluge.kr/pricing-packages/', '루지·스카이라이드', 'ADULT', NULL, 36000, NULL, 3, NULL, NULL, NULL, NULL
    UNION ALL SELECT '스카이라인 루지 부산', '부산광역시 기장군 기장읍 기장해안로 205', 'https://busan.skylineluge.kr/pricing-packages/', '루지·스카이라이드', 'ADULT', NULL, 39000, NULL, 4, NULL, NULL, NULL, NULL
    UNION ALL SELECT '스카이라인 루지 부산', '부산광역시 기장군 기장읍 기장해안로 205', 'https://busan.skylineluge.kr/pricing-packages/', '루지·스카이라이드', 'ADULT', NULL, 42000, NULL, 5, NULL, NULL, NULL, NULL
    UNION ALL SELECT '스카이라인 루지 통영', '경상남도 통영시 발개로 178 (도남동)', 'https://tongyeong.skylineluge.kr/pricing-packages/', '루지·스카이라이드', 'ADULT', NULL, 34000, NULL, 3, NULL, NULL, NULL, NULL
    UNION ALL SELECT '스카이라인 루지 통영', '경상남도 통영시 발개로 178 (도남동)', 'https://tongyeong.skylineluge.kr/pricing-packages/', '루지·스카이라이드·사진 1장', 'ADULT', NULL, 37000, NULL, 4, NULL, NULL, NULL, NULL
    UNION ALL SELECT '스카이라인 루지 통영', '경상남도 통영시 발개로 178 (도남동)', 'https://tongyeong.skylineluge.kr/pricing-packages/', '루지·스카이라이드·사진 2장', 'ADULT', NULL, 41000, NULL, 5, NULL, NULL, NULL, NULL
    UNION ALL SELECT '삼척 해양레일바이크', '강원특별자치도 삼척시 근덕면 공양왕길 2', 'https://oceanrailbike.com/sub/sub02_02.do', '2인승', NULL, NULL, 25000, NULL, NULL, 2, NULL, NULL, NULL
    UNION ALL SELECT '삼척 해양레일바이크', '강원특별자치도 삼척시 근덕면 공양왕길 2', 'https://oceanrailbike.com/sub/sub02_02.do', '4인승', NULL, NULL, 35000, NULL, NULL, 4, NULL, NULL, NULL
    UNION ALL SELECT '정선레일바이크', '강원특별자치도 정선군 여량면 노추산로 745', 'https://www.railtrip.co.kr/kr/product_view.php?client_no=10', '2인승', NULL, NULL, 30000, NULL, NULL, 2, NULL, NULL, NULL
    UNION ALL SELECT '정선레일바이크', '강원특별자치도 정선군 여량면 노추산로 745', 'https://www.railtrip.co.kr/kr/product_view.php?client_no=10', '4인승', NULL, NULL, 40000, NULL, NULL, 4, NULL, NULL, NULL
    UNION ALL SELECT '아산레일바이크', '충청남도 아산시 도고면 아산만로 199-7', 'https://www.railtrip.co.kr/kr/product_view.php?client_no=96', '2인승', NULL, NULL, 25000, NULL, NULL, 2, NULL, NULL, NULL
    UNION ALL SELECT '아산레일바이크', '충청남도 아산시 도고면 아산만로 199-7', 'https://www.railtrip.co.kr/kr/product_view.php?client_no=96', '3인승', NULL, NULL, 29000, NULL, NULL, 3, NULL, NULL, NULL
    UNION ALL SELECT '아산레일바이크', '충청남도 아산시 도고면 아산만로 199-7', 'https://www.railtrip.co.kr/kr/product_view.php?client_no=96', '4인승', NULL, NULL, 33000, NULL, NULL, 4, NULL, NULL, NULL
    UNION ALL SELECT '클럽디 오아시스', '부산광역시 해운대구 달맞이길 30 엘시티', 'https://www.clubdoasis.com/guide/charge/', '워터파크·스파 통합권', NULL, NULL, 54000, NULL, NULL, NULL, '2026-11-01', '2026-12-18', NULL
    UNION ALL SELECT '클럽디 오아시스', '부산광역시 해운대구 달맞이길 30 엘시티', 'https://www.clubdoasis.com/guide/charge/', '워터파크·스파 통합권(종일)', NULL, NULL, 54000, NULL, NULL, NULL, '2026-12-19', '2027-02-28', NULL
    UNION ALL SELECT '아쿠아필드 하남', '경기도 하남시 미사대로 750 (신장동)', 'https://aquafield.co.kr/usage.html', '워터파크 이용권', 'ADULT', NULL, 48000, NULL, NULL, NULL, NULL, NULL, '최대 6시간'
    UNION ALL SELECT '아쿠아필드 하남', '경기도 하남시 미사대로 750 (신장동)', 'https://aquafield.co.kr/usage.html', '워터파크 이용권', 'CHILD', NULL, 38000, NULL, NULL, NULL, NULL, NULL, '최대 6시간 · 36개월~초등학생'
    UNION ALL SELECT '아쿠아필드 하남', '경기도 하남시 미사대로 750 (신장동)', 'https://aquafield.co.kr/usage.html', '멀티패스', 'ADULT', NULL, 58000, NULL, NULL, NULL, NULL, NULL, '최대 9시간'
    UNION ALL SELECT '아쿠아필드 하남', '경기도 하남시 미사대로 750 (신장동)', 'https://aquafield.co.kr/usage.html', '멀티패스', 'CHILD', NULL, 48000, NULL, NULL, NULL, NULL, NULL, '최대 9시간 · 36개월~초등학생'
    UNION ALL SELECT '아쿠아필드 고양', '경기도 고양시 덕양구 고양대로 1955 (동산동)', 'https://aquafield.co.kr/usage.html', '워터파크 이용권', 'ADULT', NULL, 48000, NULL, NULL, NULL, NULL, NULL, '최대 6시간'
    UNION ALL SELECT '아쿠아필드 고양', '경기도 고양시 덕양구 고양대로 1955 (동산동)', 'https://aquafield.co.kr/usage.html', '워터파크 이용권', 'CHILD', NULL, 38000, NULL, NULL, NULL, NULL, NULL, '최대 6시간 · 36개월~초등학생'
    UNION ALL SELECT '아쿠아필드 고양', '경기도 고양시 덕양구 고양대로 1955 (동산동)', 'https://aquafield.co.kr/usage.html', '멀티패스', 'ADULT', NULL, 58000, NULL, NULL, NULL, NULL, NULL, '최대 9시간'
    UNION ALL SELECT '아쿠아필드 고양', '경기도 고양시 덕양구 고양대로 1955 (동산동)', 'https://aquafield.co.kr/usage.html', '멀티패스', 'CHILD', NULL, 48000, NULL, NULL, NULL, NULL, NULL, '최대 9시간 · 36개월~초등학생'
    UNION ALL SELECT '아쿠아필드 안성', '경기도 안성시 공도읍 서동대로 3930-39', 'https://aquafield.co.kr/usage.html', '워터파크 이용권', 'ADULT', NULL, 48000, NULL, NULL, NULL, NULL, NULL, '최대 6시간'
    UNION ALL SELECT '아쿠아필드 안성', '경기도 안성시 공도읍 서동대로 3930-39', 'https://aquafield.co.kr/usage.html', '워터파크 이용권', 'CHILD', NULL, 38000, NULL, NULL, NULL, NULL, NULL, '최대 6시간 · 36개월~초등학생'
    UNION ALL SELECT '아쿠아필드 안성', '경기도 안성시 공도읍 서동대로 3930-39', 'https://aquafield.co.kr/usage.html', '멀티패스', 'ADULT', NULL, 58000, NULL, NULL, NULL, NULL, NULL, '최대 9시간'
    UNION ALL SELECT '아쿠아필드 안성', '경기도 안성시 공도읍 서동대로 3930-39', 'https://aquafield.co.kr/usage.html', '멀티패스', 'CHILD', NULL, 48000, NULL, NULL, NULL, NULL, NULL, '최대 9시간 · 36개월~초등학생'
    UNION ALL SELECT '곤지암리조트 눈썰매장', '경기 광주시 도척면 도척윗로 278 (리조트 주소)', 'https://www.konjiamresort.co.kr/funny/funnySleddingSlope.dev', '눈썰매 이용권', NULL, 'WEEKDAY', 26000, 120, NULL, NULL, '2026-12-25', '2027-02-09', NULL
    UNION ALL SELECT '곤지암리조트 눈썰매장', '경기 광주시 도척면 도척윗로 278 (리조트 주소)', 'https://www.konjiamresort.co.kr/funny/funnySleddingSlope.dev', '눈썰매 이용권', NULL, 'WEEKDAY', 26000, 120, NULL, NULL, '2027-02-10', '2027-03-01', NULL
    UNION ALL SELECT '곤지암리조트 눈썰매장', '경기 광주시 도척면 도척윗로 278 (리조트 주소)', 'https://www.konjiamresort.co.kr/funny/funnySleddingSlope.dev', '눈썰매 이용권', NULL, 'WEEKEND', 29000, 120, NULL, NULL, '2026-12-25', '2027-02-09', NULL
    UNION ALL SELECT '곤지암리조트 눈썰매장', '경기 광주시 도척면 도척윗로 278 (리조트 주소)', 'https://www.konjiamresort.co.kr/funny/funnySleddingSlope.dev', '눈썰매 이용권', NULL, 'WEEKEND', 29000, 120, NULL, NULL, '2027-02-10', '2027-03-01', NULL
    UNION ALL SELECT '경주월드 스노우파크', '경상북도 경주시 보문로 544 (천군동)', 'https://www.gjw.co.kr/Contents/contents.php?cmsNo=DA0300', '경주월드 종일권', 'ADULT', NULL, 54000, NULL, NULL, NULL, NULL, NULL, '눈썰매장 운영일에 이용 포함'
    UNION ALL SELECT '경주월드 스노우파크', '경상북도 경주시 보문로 544 (천군동)', 'https://www.gjw.co.kr/Contents/contents.php?cmsNo=DA0300', '경주월드 종일권', 'YOUTH', NULL, 47000, NULL, NULL, NULL, NULL, NULL, '눈썰매장 운영일에 이용 포함'
    UNION ALL SELECT '경주월드 스노우파크', '경상북도 경주시 보문로 544 (천군동)', 'https://www.gjw.co.kr/Contents/contents.php?cmsNo=DA0300', '경주월드 종일권', 'CHILD', NULL, 39000, NULL, NULL, NULL, NULL, NULL, '눈썰매장 운영일에 이용 포함'
)
SELECT p.place_id, 'ADMISSION', 'NORMAL', r.ticket, r.age_band, r.day_type, r.amount, r.amount = 0,
       IF(r.passengers IS NULL, 'PERSON', 'VEHICLE'), r.duration, r.ride_count, r.passengers, 'OFFICIAL_WEBSITE',
       r.source_url, '2026-12-02 00:00:00', '2026-12-02 00:00:00', 'VERIFIED',
       r.valid_from, r.valid_until, IF(r.conditions IS NULL, NULL, JSON_QUOTE(r.conditions)),
       '2027-01-01 00:00:00',
       SHA2(CAST(JSON_ARRAY('official-admission-2026-12-02', p.place_id, r.ticket, r.age_band, r.day_type,
            r.amount, r.duration, r.ride_count, r.passengers, r.valid_from, r.valid_until) AS CHAR), 256)
FROM rates r JOIN place p ON p.name = r.name AND p.address = r.address
WHERE (SELECT COUNT(*) FROM place matched WHERE matched.name = r.name AND matched.address = r.address) = 1
  AND NOT EXISTS (
    SELECT 1 FROM place_price f WHERE f.place_id = p.place_id AND f.price_kind = 'ADMISSION'
      AND f.verification_status = 'VERIFIED' AND f.price_basis = 'NORMAL' AND f.source_url = r.source_url
      AND f.amount_krw = r.amount AND f.age_band <=> r.age_band AND f.day_type <=> r.day_type
      AND f.duration_minutes <=> r.duration AND f.use_count <=> r.ride_count AND f.passenger_count <=> r.passengers
      AND f.valid_from <=> r.valid_from AND f.valid_until <=> r.valid_until
  );
