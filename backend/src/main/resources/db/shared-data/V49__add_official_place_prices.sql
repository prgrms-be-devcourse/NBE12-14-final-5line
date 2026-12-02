-- 운영사 공식 정상 요금. 실제 확인일과 적용 기간을 보존합니다.
INSERT INTO place_price (place_id, price_kind, price_basis, age_band, day_type, amount_krw, free_of_charge, source_kind, source_url, checked_at, verified_at, verification_status, valid_from, valid_until, ticket_name, price_unit, duration_minutes, passenger_count, use_count, additional_conditions, equipment_type, equipment_included, review_due_at, evidence_key)
WITH fee (place_name, match_address, source_url, ticket_name, amount_krw, age_band, day_type, duration_minutes, price_unit, passenger_count, use_count, valid_from, valid_until, conditions, price_kind, equipment_type) AS (
    SELECT '목동아이스링크(실내)', '%양천구%안양천로 939%', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일반 개장 입장권', 4000, 'ADULT', 'WEEKDAY', NULL, 'PERSON', NULL, NULL, NULL, NULL, '공식 표의 주말 구분은 토요일·공휴일', 'ADMISSION', NULL UNION ALL
    SELECT '목동아이스링크(실내)', '%양천구%안양천로 939%', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일반 개장 입장권', 5200, 'ADULT', 'WEEKEND', NULL, 'PERSON', NULL, NULL, NULL, NULL, '공식 표의 주말 구분은 토요일·공휴일', 'ADMISSION', NULL UNION ALL
    SELECT '목동아이스링크(실내)', '%양천구%안양천로 939%', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일반 개장 입장권', 3500, 'YOUTH', 'WEEKDAY', NULL, 'PERSON', NULL, NULL, NULL, NULL, '공식 표의 주말 구분은 토요일·공휴일', 'ADMISSION', NULL UNION ALL
    SELECT '목동아이스링크(실내)', '%양천구%안양천로 939%', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일반 개장 입장권', 4500, 'YOUTH', 'WEEKEND', NULL, 'PERSON', NULL, NULL, NULL, NULL, '공식 표의 주말 구분은 토요일·공휴일', 'ADMISSION', NULL UNION ALL
    SELECT '목동아이스링크(실내)', '%양천구%안양천로 939%', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일반 개장 입장권', 3000, 'CHILD', 'WEEKDAY', NULL, 'PERSON', NULL, NULL, NULL, NULL, '공식 표의 주말 구분은 토요일·공휴일', 'ADMISSION', NULL UNION ALL
    SELECT '목동아이스링크(실내)', '%양천구%안양천로 939%', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '일반 개장 입장권', 3900, 'CHILD', 'WEEKEND', NULL, 'PERSON', NULL, NULL, NULL, NULL, '공식 표의 주말 구분은 토요일·공휴일', 'ADMISSION', NULL UNION ALL
    SELECT '목동아이스링크(실내)', '%양천구%안양천로 939%', 'https://www.mdicerink.com/mdicerink/guide/guide_01.html', '스케이트 기본 대여', 4000, NULL, NULL, 120, 'EQUIPMENT', NULL, NULL, NULL, NULL, '보증금 2,000원 별도', 'RENTAL', '스케이트' UNION ALL
    SELECT '강촌레일파크(김유정레일바이크)', '%춘천시%김유정로 1383%', 'https://www.railpark.co.kr/course/gimyujeong/schedule', '김유정 레일바이크', 40000, NULL, NULL, NULL, 'VEHICLE', 2, NULL, NULL, NULL, NULL, 'ADMISSION', NULL UNION ALL
    SELECT '강촌레일파크(김유정레일바이크)', '%춘천시%김유정로 1383%', 'https://www.railpark.co.kr/course/gimyujeong/schedule', '김유정 레일바이크', 56000, NULL, NULL, NULL, 'VEHICLE', 4, NULL, NULL, NULL, NULL, 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 오션월드', NULL, 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=10149', '종일권 · 실내 락커', 50000, 'ADULT', 'WEEKDAY', NULL, 'PERSON', NULL, NULL, '2026-10-12', '2026-12-04', '구명조끼 제외. 토·일·공휴일은 주말 요금. 휴장일은 운영사 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 오션월드', NULL, 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=10149', '종일권 · 실내 락커', 40000, 'CHILD', 'WEEKDAY', NULL, 'PERSON', NULL, NULL, '2026-10-12', '2026-12-04', '구명조끼 제외. 토·일·공휴일은 주말 요금. 휴장일은 운영사 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 오션월드', NULL, 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=10149', '종일권 · 실내 락커', 55000, 'ADULT', 'WEEKEND', NULL, 'PERSON', NULL, NULL, '2026-10-12', '2026-12-04', '구명조끼 제외. 토·일·공휴일은 주말 요금. 휴장일은 운영사 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 오션월드', NULL, 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=10149', '종일권 · 실내 락커', 45000, 'CHILD', 'WEEKEND', NULL, 'PERSON', NULL, NULL, '2026-10-12', '2026-12-04', '구명조끼 제외. 토·일·공휴일은 주말 요금. 휴장일은 운영사 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 5시간권', 75000, 'ADULT', 'WEEKDAY', 300, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 5시간 + 장비 6시간', 109000, 'ADULT', 'WEEKDAY', 300, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 5시간권', 68000, 'CHILD', 'WEEKDAY', 300, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 5시간 + 장비 6시간', 99000, 'CHILD', 'WEEKDAY', 300, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 5시간권', 91000, 'ADULT', 'WEEKEND', 300, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 5시간 + 장비 6시간', 134000, 'ADULT', 'WEEKEND', 300, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 5시간권', 82000, 'CHILD', 'WEEKEND', 300, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 5시간 + 장비 6시간', 121000, 'CHILD', 'WEEKEND', 300, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 6시간권', 79000, 'ADULT', 'WEEKDAY', 360, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 6시간 + 장비 7시간', 115000, 'ADULT', 'WEEKDAY', 360, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 6시간권', 71000, 'CHILD', 'WEEKDAY', 360, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 6시간 + 장비 7시간', 103000, 'CHILD', 'WEEKDAY', 360, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 6시간권', 95000, 'ADULT', 'WEEKEND', 360, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 6시간 + 장비 7시간', 140000, 'ADULT', 'WEEKEND', 360, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 6시간권', 86000, 'CHILD', 'WEEKEND', 360, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 6시간 + 장비 7시간', 126000, 'CHILD', 'WEEKEND', 360, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 7시간권', 83000, 'ADULT', 'WEEKDAY', 420, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 7시간 + 장비 8시간', 121000, 'ADULT', 'WEEKDAY', 420, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 7시간권', 75000, 'CHILD', 'WEEKDAY', 420, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 7시간 + 장비 8시간', 109000, 'CHILD', 'WEEKDAY', 420, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 7시간권', 99000, 'ADULT', 'WEEKEND', 420, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 7시간 + 장비 8시간', 146000, 'ADULT', 'WEEKEND', 420, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 7시간권', 89000, 'CHILD', 'WEEKEND', 420, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', NULL UNION ALL
    SELECT '비발디파크 스키장', '%홍천군%한치골길 262%', 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441', '리프트 7시간 + 장비 8시간', 131000, 'CHILD', 'WEEKEND', 420, 'PERSON', NULL, NULL, '2026-12-19', '2027-02-14', '의류 대여 제외. 12월 25일, 1월 1일, 2월 8~9일은 주말 요금 적용', 'ADMISSION', '스키 또는 스노보드 장비' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '리프트 2시간권', 69000, NULL, 'WEEKDAY', 120, 'PERSON', NULL, NULL, NULL, NULL, '26/27 시즌 정상가. 운영일은 공식 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '리프트 2시간권', 83000, NULL, 'WEEKEND', 120, 'PERSON', NULL, NULL, NULL, NULL, '26/27 시즌 정상가. 운영일은 공식 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '리프트 4시간권', 81000, NULL, 'WEEKDAY', 240, 'PERSON', NULL, NULL, NULL, NULL, '26/27 시즌 정상가. 운영일은 공식 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '리프트 4시간권', 96000, NULL, 'WEEKEND', 240, 'PERSON', NULL, NULL, NULL, NULL, '26/27 시즌 정상가. 운영일은 공식 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '리프트 6시간권', 87000, NULL, 'WEEKDAY', 360, 'PERSON', NULL, NULL, NULL, NULL, '26/27 시즌 정상가. 운영일은 공식 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '리프트 6시간권', 105000, NULL, 'WEEKEND', 360, 'PERSON', NULL, NULL, NULL, NULL, '26/27 시즌 정상가. 운영일은 공식 안내 확인', 'ADMISSION', NULL UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '스키 장비 풀세트', 36000, NULL, 'WEEKDAY', 360, 'EQUIPMENT', NULL, NULL, NULL, NULL, NULL, 'RENTAL', '스키 장비 풀세트' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '스키 장비 풀세트', 39000, NULL, 'WEEKEND', 360, 'EQUIPMENT', NULL, NULL, NULL, NULL, NULL, 'RENTAL', '스키 장비 풀세트' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '스노보드 장비 풀세트', 36000, NULL, 'WEEKDAY', 360, 'EQUIPMENT', NULL, NULL, NULL, NULL, NULL, 'RENTAL', '스노보드 장비 풀세트' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '스노보드 장비 풀세트', 39000, NULL, 'WEEKEND', 360, 'EQUIPMENT', NULL, NULL, NULL, NULL, NULL, 'RENTAL', '스노보드 장비 풀세트' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '스키 플레이트 또는 보드 데크', 21000, NULL, 'WEEKDAY', 360, 'EQUIPMENT', NULL, NULL, NULL, NULL, NULL, 'RENTAL', '스키 플레이트 또는 보드 데크' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '스키 플레이트 또는 보드 데크', 26000, NULL, 'WEEKEND', 360, 'EQUIPMENT', NULL, NULL, NULL, NULL, NULL, 'RENTAL', '스키 플레이트 또는 보드 데크' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '스키 또는 보드 부츠', 19000, NULL, 'WEEKDAY', 360, 'EQUIPMENT', NULL, NULL, NULL, NULL, NULL, 'RENTAL', '스키 또는 보드 부츠' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '스키 또는 보드 부츠', 23000, NULL, 'WEEKEND', 360, 'EQUIPMENT', NULL, NULL, NULL, NULL, NULL, 'RENTAL', '스키 또는 보드 부츠' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '의류 풀세트 · 4시간 이하', 28000, NULL, NULL, NULL, 'EQUIPMENT', NULL, NULL, NULL, NULL, '의류는 현장 접수', 'RENTAL', '의류 풀세트' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '의류 풀세트 · 4시간 초과', 36000, NULL, NULL, NULL, 'EQUIPMENT', NULL, NULL, NULL, NULL, '의류는 현장 접수', 'RENTAL', '의류 풀세트' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '의류 상의 또는 하의 · 4시간 이하', 22000, NULL, NULL, NULL, 'EQUIPMENT', NULL, NULL, NULL, NULL, '의류는 현장 접수', 'RENTAL', '의류 상의 또는 하의' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '의류 상의 또는 하의 · 4시간 초과', 27000, NULL, NULL, NULL, 'EQUIPMENT', NULL, NULL, NULL, NULL, '의류는 현장 접수', 'RENTAL', '의류 상의 또는 하의' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '헬멧 · 4시간 이하', 9000, NULL, NULL, NULL, 'EQUIPMENT', NULL, NULL, NULL, NULL, '당일 대여', 'RENTAL', '헬멧' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '헬멧 · 4시간 초과', 12000, NULL, NULL, NULL, 'EQUIPMENT', NULL, NULL, NULL, NULL, '당일 대여', 'RENTAL', '헬멧' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '바이저 · 4시간 이하', 20000, NULL, NULL, NULL, 'EQUIPMENT', NULL, NULL, NULL, NULL, '당일 대여', 'RENTAL', '바이저' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '바이저 · 4시간 초과', 25000, NULL, NULL, NULL, 'EQUIPMENT', NULL, NULL, NULL, NULL, '당일 대여', 'RENTAL', '바이저' UNION ALL
    SELECT '곤지암리조트 스키장', '%광주시%도척윗로 278%', 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '보호대', 10000, NULL, NULL, NULL, 'EQUIPMENT', NULL, NULL, NULL, NULL, '당일 대여', 'RENTAL', '보호대' UNION ALL
    SELECT '곤지암리조트 눈썰매장', NULL, 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '눈썰매 2시간권 · 성수기', 26000, NULL, 'WEEKDAY', 120, 'PERSON', NULL, NULL, '2026-12-25', '2027-02-09', '1인 1튜브. 36개월 미만 및 65세 이상 탑승 제한', 'ADMISSION', NULL UNION ALL
    SELECT '곤지암리조트 눈썰매장', NULL, 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '눈썰매 2시간권 · 성수기', 29000, NULL, 'WEEKEND', 120, 'PERSON', NULL, NULL, '2026-12-25', '2027-02-09', '1인 1튜브. 36개월 미만 및 65세 이상 탑승 제한', 'ADMISSION', NULL UNION ALL
    SELECT '곤지암리조트 눈썰매장', NULL, 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '눈썰매 2시간권 · 비수기', 26000, NULL, 'WEEKDAY', 120, 'PERSON', NULL, NULL, '2027-02-10', '2027-03-01', '1인 1튜브. 36개월 미만 및 65세 이상 탑승 제한', 'ADMISSION', NULL UNION ALL
    SELECT '곤지암리조트 눈썰매장', NULL, 'https://m.konjiamresort.co.kr/ski/skiInfo.dev', '눈썰매 2시간권 · 비수기', 29000, NULL, 'WEEKEND', 120, 'PERSON', NULL, NULL, '2027-02-10', '2027-03-01', '1인 1튜브. 36개월 미만 및 65세 이상 탑승 제한', 'ADMISSION', NULL
)
SELECT p.place_id, fee.price_kind, 'NORMAL', fee.age_band, fee.day_type, fee.amount_krw, FALSE, 'OFFICIAL_WEBSITE',
       fee.source_url, '2026-12-02 00:00:00', '2026-12-02 00:00:00', 'VERIFIED', fee.valid_from, fee.valid_until,
       fee.ticket_name, fee.price_unit, fee.duration_minutes, fee.passenger_count, fee.use_count,
       IF(fee.conditions IS NULL, NULL, JSON_QUOTE(fee.conditions)), fee.equipment_type,
       IF(fee.equipment_type IS NOT NULL AND fee.price_kind = 'ADMISSION', TRUE, NULL),
       '2027-01-01 00:00:00',
       SHA2(CONCAT_WS('|', 'official-2026-12-02', p.place_id, fee.ticket_name, fee.age_band, fee.day_type, fee.passenger_count), 256)
FROM fee
JOIN place p ON p.name = fee.place_name AND (fee.match_address IS NULL OR p.address LIKE fee.match_address)
WHERE p.publish_status = 1
AND (SELECT COUNT(*) FROM place matched WHERE matched.name = fee.place_name
     AND (fee.match_address IS NULL OR matched.address LIKE fee.match_address) AND matched.publish_status = 1) = 1;

-- 연중 운영을 운영사에서 명시한 시설의 탐색 계절을 보완합니다.
INSERT IGNORE INTO place_activity_season(place_activity_id, season)
SELECT pa.place_activity_id, seasons.season
FROM place_activity pa JOIN place p ON p.place_id = pa.place_id
JOIN activity_type t ON t.activity_type_id = pa.activity_type_id
CROSS JOIN (SELECT 'SPRING' AS season UNION ALL SELECT 'SUMMER' UNION ALL SELECT 'AUTUMN' UNION ALL SELECT 'WINTER') seasons
WHERE (p.name = '목동아이스링크(실내)' AND p.address LIKE '%양천구%안양천로 939%' AND t.name = '아이스스케이팅')
   OR (p.name = '비발디파크 오션월드' AND t.name = '워터파크');

UPDATE place_activity pa JOIN place p ON p.place_id = pa.place_id
JOIN activity_type t ON t.activity_type_id = pa.activity_type_id
SET pa.environment_type = 'INDOOR'
WHERE p.name = '목동아이스링크(실내)' AND p.address LIKE '%양천구%안양천로 939%'
  AND t.name = '아이스스케이팅' AND pa.environment_type IS NULL;
