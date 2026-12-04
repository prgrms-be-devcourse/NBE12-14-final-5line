# OUTPICK 장소 데이터 수집

기존 서비스 코드 및 DB와 분리된 로컬 수집 공간입니다. 수집 후보는 자동 공개하거나 DB에 삽입하지 않습니다.

## 현재 지원하는 원본

- 전국 공공체육시설 현황 2026-07 CSV (`utf-8-sig`)
- 해양수산부 해수욕장 목록 2021-05-01 CSV (`cp949`)

실행:

```sh
python3 data-collection/scripts/collect_local_data.py \
  --facilities /path/to/KS_WNTY_PUBLIC_PHSTRN_FCLTY_STTUS_202607.csv \
  --beaches /path/to/beach-list.csv \
  --output data-collection/processed/local-20261126
```

모든 후보는 운영 여부와 일반인 이용 가능 여부가 미검증입니다. `FCLTY_STATE_CD`는 공식 코드북 없이 해석하지 않습니다. `DEL_AT=Y`만 제외 후보로 구분합니다. 2021년 해수욕장 목록에는 주소·좌표·현재 개장 여부가 없습니다. `candidate_id`는 정제 단계의 식별 보조값이며 공식 원본 ID가 아닙니다.

`report.json`의 `db_ready_count`는 검수 완료 전까지 0입니다. CSV 결과와 실제 `.env`는 Git에서 제외합니다. API 호출 스크립트는 세부 명세 확인 후 추가합니다.

## 행정안전부 수영장업 API

공식 Swagger의 `GET /info`는 `serviceKey`, `pageNo`, `numOfRows`를 요구하며 한 페이지 최대 100건입니다. API의 `totalCount`를 기준으로 전체 페이지를 수집합니다. 인증키가 들어간 URL은 기록하지 않고 원본 응답과 페이지별 체크섬만 보존합니다.

```sh
export PUBLIC_DATA_API_KEY='로컬에서만 입력'
python3 data-collection/scripts/collect_mois_swimming.py --output data-collection/raw/mois-swimming
```

`--max-pages 1`로 소량 검증할 수 있습니다. 워터파크만 필요할 때는 공식 `cond[BPLC_NM::LIKE]` 조건으로 `워터`, `아쿠아`, `물놀이`를 각각 별도 출력 폴더에 수집한 뒤 `filter_waterparks.py`로 강한 이름 후보와 약한 이름 검토 대상을 나눕니다. 이 결과도 실제 워터파크 여부와 일반인 이용 가능 여부는 미검증입니다. 영업상태 코드와 일반인 이용 가능 여부를 별도로 확인해야 합니다.

## 2026-11-26 로컬 DB 시연용 장소 교체

사용자 요청에 따라 `data-collection/reports/local-before-place-replacement-20261126.sql`로 로컬 MySQL을 백업한 뒤, 기존 공개 장소 1건을 숨기고 730건을 공개 목록에 반영했습니다. 기존 행과 연결 데이터는 삭제하지 않았습니다. 입력은 `processed/nationwide-20261126/all_source_candidates.csv`이며 폐업·휴업·중복 검토 그룹·WGS84 좌표 누락·주소 누락 후보는 제외했습니다. 반영된 730건은 관광공사 306건과 전국 공공체육시설 424건입니다. `operation_status=UNVERIFIED`와 `source_record`를 남겼으며 실제 방문 가능성은 확인되지 않았습니다. 이 데이터는 로컬 개발 DB의 시연용 목록입니다.

동일 조건 재실행 시 출처 유형과 원본 ID로 기존 장소를 재사용합니다. 운영 DB에는 실행하지 마세요.

## 2026-11-27 기준 데이터

기준 파일은 `seed/outpick_filtered_review.json`(626건)과 `seed/raw_api_data.json`이다. 이전 726건 CSV는 폐기했으며 로컬 반복 시드는 비활성화했다. 검수 파일 626건만 현재 기준이다. `importFilteredPlaceCandidates`는 검수 후보를 저장한다. `materializeReviewedBeaches`는 두 파일에서 TourAPI `contentId`와 좌표가 일치하는 신규 장소만 로컬 `place` 초안으로 등록하며 기존 장소 ID를 보존한다. 실행 인수는 `../data-collection/seed/outpick_filtered_review.json ../data-collection/seed/raw_api_data.json --apply`이고 DB 환경변수가 필요하다. 이어서 `materializePendingCandidates --args="--apply"`로 남은 후보를 좌표·운영 상태를 꾸미지 않고 비공개 Place 초안으로 등록한다. 공개 여부와 운영 상태는 자동 확정하지 않는다.
