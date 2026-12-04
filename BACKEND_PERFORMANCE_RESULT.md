# OUTPICK 백엔드 성능 개선 결과

2026-12-03 · 기준 develop `7d7c809ef4d2685ca7becceca173602913eee2e7` · 비교 대상은 커밋하지 않은 로컬 작업본. 모든 부하와 인덱스 쓰기 측정은 별도의 임시 MySQL에서 수행했다.

## 결과 요약

50,000개 장소에서 비회원 추천의 단독 웜 p95가 **1,395.74 → 16.40 ms**로 바뀌었다(98.8% 감소). 장소 세 곳의 당일 비교는 **9 → 3 HTTP**, SQL **78 → 27회**였다. 풀 크기는 10으로 유지했다.

![Warm HTTP p95](performance/backend-optimization/comparison.svg)

## 측정 계약과 증거

Apple M1 Pro 16 GiB, macOS Darwin 23.6.0, Corretto 25.0.4/G1, JVM 4 CPU·256–768 MiB, MySQL 8.4.13 2 CPU·1,200 MiB, InnoDB 버퍼 256 MiB. 각 변형을 순차 실행했다. JVM·부하 발생기는 같은 호스트이고 MySQL은 Docker VM에 있다. 기존 Python HTTP 클라이언트·합성 데이터 생성기·JMX 감시기를 재사용했다. TLS·Nginx·브라우저 렌더링 시간은 범위 밖이다.
기존 5표본 기반 추천 p95 중앙값 1,201 ms는 역사적 기준이다. 아래 비교는 두 버전을 동일 조건에서 다시 측정한 결과만 사용한다. matrix는 각 버전마다 같은 DB에서 692→1,000→10,000→50,000개로 증설하고, 엔드포인트별 워밍업 3회 뒤 1 VU × 10초 × 3회 혼합 호출한다. 별도 isolated 실행은 50,000개를 먼저 만들고 추천 10회 워밍업 후 60개 × 3회, think time 25 ms, KPI는 180표본 통합 nearest-rank p95다. 혼합 부하의 회차별 p95 중앙값과 구분한다.
보호 조건은 HTTP 실패, 지연 및 JVM 힙·풀 대기열이다. 단독 추천의 첫 예비 실행은 일시적인 3초 초과로 중단되어 KPI에서 제외했다. 단독 1 VU의 최종 재측정은 두 변형 모두 3회 연속 3초 초과, HTTP 오류 또는 자원 경보에서 중단한다. pool 실험만 동일한 Micrometer 계측 클래스를 두 임시 빌드에 추가한다.
50,000건은 공통 장소와 합성 장소를 합한 물리 행 수다. 조회할 수 있는 공개 장소는 두 버전 모두 46,069곳이었다. 같은 데이터셋에서 후기 27,116건, 즐겨찾기 29,582건, 가격 12,579건이다. 개선본은 HEAD와 동일한 기준 커밋 위에 이번 변경 및 기존 미커밋 조사 Import 명령이 있는 작업본으로 빌드했다. 측정에서 해당 Import 명령은 실행하지 않았다.

| 장소 | 버전 | 총 HTTP 표본 | 평균 ms | p50 | p95 | p99 | RPS | 오류 % |
|---|---|---|---|---|---|---|---|---|
| 692 | before | 570 | 24.43 | 21.95 | 38.37 | 60.21 | 18.87 | 0.00 |
| 692 | after | 627 | 17.28 | 17.70 | 23.75 | 30.63 | 20.79 | 0.00 |
| 1000 | before | 585 | 19.93 | 18.42 | 30.44 | 41.96 | 20.69 | 0.00 |
| 1000 | after | 651 | 14.82 | 15.21 | 18.61 | 21.68 | 21.60 | 0.00 |
| 10000 | before | 333 | 62.49 | 41.49 | 157.43 | 178.08 | 10.97 | 0.00 |
| 10000 | after | 574 | 20.72 | 20.56 | 34.98 | 37.67 | 19.11 | 0.00 |
| 50000 | before | 75 | 381.61 | 182.88 | 1,379.45 | 1,399.57 | 2.44 | 0.00 |
| 50000 | after | 337 | 58.31 | 58.02 | 113.17 | 120.11 | 11.12 | 0.00 |

위 표의 지표는 목록·한글검색·거리·지도·추천 혼합 부하의 3회차별 측정값 중앙값이다. 표본 수만 3회 합계다. 피크와 목표치는 이 표에서 추정하지 않았다.

## B01 · 비회원 추천

기존 쿼리는 모든 공개 후보에 대해 즐겨찾기·후기 집계, 전역 최대 인기도 계산, 종목별 ROW_NUMBER 및 다양성 정렬을 매번 수행했다. 무작위 사전 LIMIT는 상위 후보 누락 위험이 있고 전체 카드 캐싱은 비공개 변경 직후 노출될 수 있다. 선택한 방법은 기존 전체 랭킹에서 상위 30개 ID와 정규화 분모만 보관하고, 적중 시 인기도 집계와 조인을 해당 ID로 제한하는 방식이다.
키는 비회원 + 위치 미제공 + 카테고리 + 현재 계절이다. 프로세스별 최대 32개 LRU, TTL 60초다. 공개·종목·이미지·점수 입력은 매번 DB에서 다시 조회한다. 후보 수가 줄거나 후보의 인기도가 캐시 분모보다 커지면 전체 랭킹을 다시 계산한다. 새로 공개되거나 후보 밖에서 상승한 장소, 분모 하락은 TTL 안에 반영된다. 회원·위치 기반 요청은 공유하지 않는다. 콜드 미스는 여전히 전체 집계이고 동시 미스는 중복 계산할 수 있다.

| 버전 | 표본 | 평균 ms | p50 | p95 | p99 | 최대 | RPS | 오류 % |
|---|---|---|---|---|---|---|---|---|
| before | 180 | 1,292.72 | 1,272.37 | 1,395.74 | 1,735.49 | 3,415.38 | 0.76 | 0.00 |
| after | 180 | 12.92 | 12.38 | 16.40 | 31.85 | 41.57 | 22.74 | 0.00 |

- before 회차별 p95(ms) 1,640.68, 1,349.14, 1,357.82
- after 회차별 p95(ms) 15.08, 16.51, 18.96
- after 새 JVM의 첫 추천 요청(단일 관측) 1,036.34 ms

동일한 정적 데이터에서 추천 순서와 점수를 포함한 전체 응답이 일치했다. 비공개 전환 직후의 처리는 별도 회귀 테스트로 검사했다.
- before 추천 EXPLAIN ANALYZE 최상위 연산 `-> Limit: 10 row(s)  (actual time=1851..1851 rows=10 loops=1)`
- after 추천 EXPLAIN ANALYZE 최상위 연산 `-> Limit: 30 row(s)  (actual time=1.48..1.49 rows=30 loops=1)`

새 JVM에서 첫 추천을 호출한 별도 대조 실험(버전별 1회)은 1,492.68 → 904.04 ms였다. DB 버퍼까지 완전히 비운 시험은 아니다.

## B03 · 당일 세 장소 비교

조사 API는 검수 대기만 제공하고 기존 비교 UI는 VERIFIED만 남겨 그 응답을 모두 버렸다. 또한 상세 응답의 검증 가격과 같은 날짜의 가격을 다시 가져왔다. 상세 응답에 서버 산정 priceDate를 더해 서울 기준 같은 날짜만 재사용하고 다른 날짜는 개별 검증 API를 호출한다. 구형 응답에 날짜가 없어도 해당 날짜로 조회한다. 조사·검증 API 직접 호출 경로도 기존 별칭 해결 후 scalar 공개 검사를 사용한다. 별도 비교 API를 추가하지 않았다.

| 버전 | HTTP | SQL 중앙 | 전송 bytes | 작업 평균 ms | p50 | p95 | p99 |
|---|---|---|---|---|---|---|---|
| before | 9 | 78 | 40456 | 104.85 | 103.37 | 165.27 | 165.27 |
| after | 3 | 27 | 21134 | 19.19 | 17.91 | 24.40 | 24.40 |

세 스키장의 공개 상세 데이터를 사용했다. 3개씩 병렬 요청하는 HTTP 작업 12회, SQL은 별도 3회 순차 추적했다. 타 날짜의 6 HTTP는 코드 경로 산정이며 위 실측은 당일 3곳 기준이다. 12샘플의 p99는 최대값이다.

## B02 및 B04 · 검색 비용과 정확성

공개 종목 ID를 작은 차원 테이블에서 결정해 SELECT와 COUNT가 같은 조건을 사용한다. 목록은 size+1을 읽고 마지막 페이지로 확정되면 전체 건수를 산출한다. 기본 응답은 정확한 totalElements를 유지한다. 정적 장소 인덱스 수집만 includeTotal=false를 사용한다. 지도 화면은 전체 건수를 쓰므로 이를 유지한다. 검색어의 이스케이프된 한글 중간 일치와 지역 별칭·상하위 매칭도 유지한다.
이름순에는 (publish_status,name,place_id), 거리순에는 (publish_status,latitude,longitude) 보조 인덱스를 추가했다. 거리순은 얕은 페이지에서 위도 범위로 후보를 찾고 기존 구면 코사인으로 0.5도 원 안을 정확히 검사한다. 해당 원 안에서 offset+size+1을 채운 경우에만 반환한다. 부족하면 거리 무제한 쿼리로 다시 조회하고 NULL 좌표 정렬과 ID 동률 규칙을 보존한다. WHERE EXISTS와 필터가 포함된 전역 최근접 정렬을 MySQL 공간 인덱스만으로 대체하지 않았다. 별도 SRID 컬럼이나 FULLTEXT는 도입하지 않았다.

| 대상 | 버전 | HTTP p95¹ | SQL 수 | SQL ms | 검사 행 | 정렬 행 | 임시 테이블 |
|---|---|---|---|---|---|---|---|
| list | before | 199.26 | 4.00 | 186.32 | 199,948.00 | 40.00 | 2.00 |
| list | after | 63.49 | 5.00 | 41.91 | 92,573.00 | 20.00 | 0.00 |
| map | before | 123.74 | 4.00 | 107.89 | 117,829.00 | 8,431.00 | 0.00 |
| map | after | 65.75 | 5.00 | 49.37 | 55,032.00 | 20.00 | 0.00 |
| distance | before | 230.74 | 4.00 | 204.56 | 199,934.00 | 40.00 | 2.00 |
| distance | after | 120.11 | 5.00 | 91.24 | 138,724.00 | 5,684.00 | 0.00 |
| keyword | before | 139.98 | 4.00 | 123.03 | 196,884.00 | 4,590.00 | 2.00 |
| keyword | after | 64.83 | 5.00 | 43.91 | 51,239.00 | 20.00 | 0.00 |
| popular | before | 1,399.57 | 2.00 | 1,297.80 | 46,423.00 | 46,079.00 | 9.00 |
| popular | after | 11.19 | 1.00 | 3.60 | 67.00 | 60.00 | 5.00 |


![Rows examined](performance/backend-optimization/sql-rows.svg)

| 50k 엔드포인트 | 검사 행 증감 | SQL 누적 시간 증감 | HTTP p95 증감 |
|---|---|---|---|
| list | 53.7% 감소 | 77.5% 감소 | 68.1% 감소 |
| map | 53.3% 감소 | 54.2% 감소 | 46.9% 감소 |
| distance | 30.6% 감소 | 55.4% 감소 | 47.9% 감소 |
| keyword | 74.0% 감소 | 64.3% 감소 | 53.7% 감소 |
| popular | 99.9% 감소 | 99.7% 감소 | 99.2% 감소 |

¹ 각 10초 측정의 p95 중앙값이다. SQL 수·시간·검사 행은 Performance Schema의 별도 추적 3회 중앙값이다. SQL 시간은 DB 실행시간이며 네트워크 포함 JDBC 왕복 시간과 다르다.

**50,000개 실행 계획** · 아래는 각 계획의 최상위 연산과 actual time(ms)이다. 전체 트리와 사용한 인덱스는 raw의 public_sql_plans.json 및 recommendation_plan.json에 있다.
- list before · `-> Limit: 20 row(s)  (actual time=135..135 rows=20 loops=1)` / `-> Aggregate: count(p1_0.place_id)  (cost=7666 rows=1) (actual time=79.9..79.9 rows=1 loops=1)`
- list after · `-> Limit: 21 row(s)  (cost=20350 rows=21) (actual time=0.6..0.729 rows=21 loops=1)` / `-> Aggregate: count(p1_0.place_id)  (cost=13860 rows=1) (actual time=69.1..69.1 rows=1 loops=1)`
- map before · `-> Limit: 20 row(s)  (cost=1603 rows=20) (actual time=54.3..54.5 rows=20 loops=1)` / `-> Aggregate: count(p1_0.place_id)  (cost=341 rows=1) (actual time=67.3..67.3 rows=1 loops=1)`
- map after · `-> Limit: 21 row(s)  (cost=465 rows=21) (actual time=1.7..2.13 rows=21 loops=1)` / `-> Aggregate: count(p1_0.place_id)  (cost=388 rows=1) (actual time=54.7..54.7 rows=1 loops=1)`
- distance before · `-> Limit: 20 row(s)  (actual time=203..203 rows=20 loops=1)` / `-> Aggregate: count(p1_0.place_id)  (cost=7666 rows=1) (actual time=73.3..73.3 rows=1 loops=1)`
- distance after · `-> Limit: 21 row(s)  (cost=6928 rows=21) (actual time=54.9..55 rows=21 loops=1)` / `-> Aggregate: count(p1_0.place_id)  (cost=13860 rows=1) (actual time=52.2..52.2 rows=1 loops=1)`
- keyword before · `-> Limit: 20 row(s)  (cost=76.8e+6 rows=20) (actual time=73.4..73.4 rows=20 loops=1)` / `-> Aggregate: count(p1_0.place_id)  (cost=16.1e+6 rows=1) (actual time=74.7..74.7 rows=1 loops=1)`
- keyword after · `-> Limit: 21 row(s)  (cost=4442 rows=21) (actual time=0.271..0.584 rows=21 loops=1)` / `-> Aggregate: count(p1_0.place_id)  (cost=3122 rows=1) (actual time=51.6..51.6 rows=1 loops=1)`
- before · place 전체 보조 인덱스 5.03 MiB (InnoDB 통계), 이름·위도 1,000건 UPDATE 후 롤백 5회 중앙 18.55 ms. 실행시간은 UPDATE만 포함한다.
- after · place 전체 보조 인덱스 11.06 MiB (InnoDB 통계), 이름·위도 1,000건 UPDATE 후 롤백 5회 중앙 22.73 ms. 실행시간은 UPDATE만 포함한다.
- list 개선본 COUNT 생략 시 검사 293행 / SQL 2.50 ms (3회 중앙).
- map 개선본 COUNT 생략 시 검사 547행 / SQL 2.33 ms (3회 중앙).

**인덱스만 바꾼 대조 실험** · 개선 쿼리와 50k 데이터를 고정하고 두 보조 인덱스를 함께 INVISIBLE, VISIBLE 순서로 설정했다. 플랜 워밍 후 각 API를 3회씩 측정했다. 물리 인덱스가 두 경우 모두 존재하므로 아래는 읽기 경로 비교다.

| API | 옵티마이저 사용 | SQL ms 중앙 | 검사 행 중앙 | 데이터 SELECT 실행 계획(최상위) |
|---|---|---|---|---|
| list | INVISIBLE | 94.91 | 138,903.00 | -> Limit: 21 row(s)  (cost=20336 rows=21) (actual time=50.7..50.8 rows=21 loops=1) |
| list | VISIBLE | 39.68 | 92,708.00 | -> Limit: 21 row(s)  (cost=20336 rows=21) (actual time=0.199..0.289 rows=21 loops=1) |
| map | INVISIBLE | 84.65 | 101,104.00 | -> Limit: 21 row(s)  (cost=5433 rows=21) (actual time=35.2..35.2 rows=21 loops=1) |
| map | VISIBLE | 46.27 | 55,161.00 | -> Limit: 21 row(s)  (cost=465 rows=21) (actual time=0.135..0.349 rows=21 loops=1) |
| distance | INVISIBLE | 78.21 | 138,835.00 | -> Limit: 21 row(s)  (cost=6923 rows=21) (actual time=49.5..49.5 rows=21 loops=1) |
| distance | VISIBLE | 89.90 | 138,835.00 | -> Limit: 21 row(s)  (cost=6923 rows=21) (actual time=55.6..55.7 rows=21 loops=1) |
| keyword | INVISIBLE | 81.22 | 97,241.00 | -> Limit: 21 row(s)  (cost=8413 rows=21) (actual time=36.4..36.4 rows=21 loops=1) |
| keyword | VISIBLE | 44.64 | 51,356.00 | -> Limit: 21 row(s)  (cost=4439 rows=21) (actual time=0.133..0.433 rows=21 loops=1) |

이름순 목록은 두 인덱스를 보이게 했을 때 데이터 SELECT가 50.8 → 0.289 ms로 줄었다. 같은 실험에서 거리순의 요청당 SQL 중앙값은 78.21 → 89.90 ms, 검사 행은 138,835 → 138,835였다. 거리순 전체 개선을 좌표 인덱스 단독 효과로 볼 수 없다. 이 계획에서 좌표 인덱스는 공개 상태 COUNT의 covering lookup에 쓰였다. 두 인덱스를 개별적으로 켜고 끈 4개 조합은 미측정이다.
V63은 보조 인덱스만 추가한다. 실제 배포 전에는 운영 복제본에서 인덱스 빌드 소요 시간, 여유 디스크, 메타데이터 락 대기와 복제 지연을 별도로 확인해야 한다. 문제가 있으면 애플리케이션을 이전 버전으로 되돌린 뒤 인덱스 제거가 필요할 때 새 Flyway 버전에서 DROP INDEX를 적용한다. 적용된 V63의 체크섬은 수정하지 않는다.
프런트의 usePlaces는 필터·지도 범위·카탈로그를 React Query 키로 쓰며 카탈로그 준비 전에는 검색을 미룬다. 같은 키의 진행 중 요청을 공유한다. 다른 반경·좌표까지 같은 요청으로 취급하면 마커가 누락될 수 있어 경계 반올림을 도입하지 않았다. 실제 사용자 드래그 시 요청 횟수는 별도 계측하지 않았다.

**결과 대조**
- 장소 692개 · 목록/종목/지역/한글 검색/거리/경계상자 × 페이지 0/1/10의 ID·순서·정확한 total 일치 18/18.
- 장소 1,000개 · 목록/종목/지역/한글 검색/거리/경계상자 × 페이지 0/1/10의 ID·순서·정확한 total 일치 18/18.
- 장소 10,000개 · 목록/종목/지역/한글 검색/거리/경계상자 × 페이지 0/1/10의 ID·순서·정확한 total 일치 18/18.
- 장소 50,000개 · 목록/종목/지역/한글 검색/거리/경계상자 × 페이지 0/1/10의 ID·순서·정확한 total 일치 18/18.

## B05 · 커넥션, JVM 및 DB

공통 692건에서 10 VU 안정성을 확인한 뒤 단계별로 올렸다. 같은 Hikari 10개로 비교했다. 아래 계측은 풀 타이머가 들어간 별도 실행이다. acquire는 커넥션 획득 시간, usage는 반환까지 점유 시간이며 각각 구간 누계 차 / 횟수다. 전체 트랜잭션이 항상 커넥션 1회와 일치하지는 않는다.

| 버전 | VU | 결과 | 초 | 관측 RPS | 오류 % | p95 ms | 최대 활성 | 최대 대기 | 획득 ms | 점유 ms | JVM CPU cores | 최대 힙 MiB | GC ms |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| before | 10 | 종료 | 5.06 | 173.82 | 0.00 | 52.65 | 10.00 | 0.00 | 0.01 | 23.50 | 1.92 | 231.50 | 85.00 |
| before | 50 | 중단 | 2.60 | 201.57 | 0.00 | 467.26 | 10.00 | 36.00 | 156.10 | 49.28 | 1.74 | 123.81 | 54.00 |
| after | 10 | 종료 | 5.03 | 198.14 | 0.00 | 33.86 | 5.00 | 0.00 | 0.01 | 17.30 | 2.04 | 192.82 | 40.00 |
| after | 50 | 중단 | 2.44 | 397.88 | 0.00 | 196.32 | 10.00 | 29.00 | 66.43 | 24.23 | 2.39 | 202.58 | 47.00 |

조기 종료된 구간의 순간 RPS로 처리 용량을 산출할 수 없다. 표에 없는 상위 단계는 보호 조건에 따라 수행하지 않았다. JVM 값은 1초 샘플, 풀 타이머는 0.5초 샘플로 짧은 구간의 극값을 놓칠 수 있다.
50 VU에서 최대 대기 36 → 29개, 평균 획득 156.10 → 66.43 ms, 점유 49.28 → 24.23 ms였다. 두 변형 모두 풀 10개를 소진하고 중단했다. 아래 연속 구간 외삽으로 100·200 VU를 평가하지 않았다.

| 부하 | DB CPU cores | 측정구간 초 | 블록 읽기 MiB | 블록 쓰기 MiB |
|---|---|---|---|---|
| before 50 VU | 1.60 | 2.15 | 0.00 | 0.00 |
| after 50 VU | 1.50 | 1.85 | 0.00 | 0.00 |

50 VU에서 짧은 관측 동안 물리 읽기 대기보다 DB CPU 사용과 풀 대기가 두드러졌다. API별 JDBC 왕복 시간 및 디스크 대기 시간 분해는 미계측이다.
Connector/J와 Spring 트랜잭션은 같은 두 버전의 임시 빌드에만 관측기를 추가하여 별도로 비교했다. 전자는 최상위 드라이버 명령의 preProcess~postProcess 경과 시간, 후자는 트랜잭션 begin 직전부터 commit 또는 rollback 종료까지다. 두 지표의 분모가 다르며 서로 더할 수 없다. 원문 SQL·파라미터·회원 식별자는 수집하지 않았다.

| 버전 | VU | 관측 초 | JDBC 명령 수 | 명령당 평균 ms | 완료 트랜잭션 | 트랜잭션당 평균 ms |
|---|---|---|---|---|---|---|
| before | 10 | 4.86 | 8697 | 1.92 | 864 | 20.81 |
| before | 50 | 2.29 | 7839 | 2.68 | 784 | 104.38 |
| after | 10 | 4.62 | 8652 | 1.69 | 887 | 17.77 |
| after | 50 | 2.02 | 7503 | 2.50 | 770 | 98.59 |

50 VU 별도 계측에서 JDBC 명령당 평균은 2.68 → 2.50 ms, 스프링 트랜잭션당 평균은 104.38 → 98.59 ms였다. 트랜잭션에는 연결 획득과 여러 명령이 포함된다. 이 짧은 구간으로 엔드포인트별 비용을 추정할 수 없다. [드라이버·트랜잭션 집계](performance/backend-optimization/driver_summary.csv)

| 50k 순차 15요청 | 구간 초 | DB 컨테이너 CPU cores | 장치 읽기 MiB | 쓰기 MiB | 버퍼 풀 물리 읽기 | MySQL 트랜잭션 평균 ms |
|---|---|---|---|---|---|---|
| before | 9.87 | 0.75 | 0.28 | 106.12 | 2 | 248.15 |
| after | 5.10 | 0.54 | 0.84 | 0.20 | 2 | 55.19 |

이 구간은 5종 API × 3회와 계측 SELECT, DB 배경 작업을 포함한다. SQL과 DB CPU를 분리 관찰했지만 이 수치를 50 VU의 디스크 포화나 개별 JDBC 메서드 비용으로 해석할 수 없다. 커넥션 크기 조정 근거로 삼지 않았다.

## 변경 파일, 검증과 재실행

변경한 서비스 파일 (경로는 저장소 기준)
- `backend/src/main/java/com/outpick/domain/place/dto/PlacePageResponse.java`
- `backend/src/main/java/com/outpick/domain/place/dto/PlaceSearchRequest.java`
- `backend/src/main/java/com/outpick/domain/place/dto/PlaceVerifiedDetailsResponse.java`
- `backend/src/main/java/com/outpick/domain/place/repository/PlaceDetailRepository.java`
- `backend/src/main/java/com/outpick/domain/place/repository/PlaceSearchRepository.java`
- `backend/src/main/java/com/outpick/domain/place/service/PlaceResearchDetailsService.java`
- `backend/src/main/java/com/outpick/domain/place/service/PlaceVerifiedDetailsService.java`
- `backend/src/main/java/com/outpick/domain/place/service/RecommendationService.java`
- `backend/src/test/java/com/outpick/domain/place/PlaceDetailApiTests.java`
- `backend/src/test/java/com/outpick/domain/place/PlaceSearchApiTests.java`
- `backend/src/test/java/com/outpick/domain/place/RecommendationApiTests.java`
- `backend/src/test/java/com/outpick/domain/place/SharedPlaceMigrationTests.java`
- `frontend/src/domains/place/comparison/Comparison.tsx`
- `frontend/src/domains/place/lib/placeIndex.ts`
- `frontend/src/domains/place/types/placeApi.type.ts`
- `frontend/src/domains/place/comparison/Comparison.requests.test.tsx`
- `backend/src/main/resources/db/migration/V63__index_public_place_search.sql`
- `performance/backend-optimization/{run.sh,probe.py,PoolMonitor.java,TransactionTimer.java,DriverTimer.java,mysql_resources.py,archive_run.py,summarize.py}` 및 raw/집계/그래프. 기존 performance/backend-baseline과 기준 보고서 3개를 보존했다.

- 백엔드 전체 `gradle -p backend --offline test bootJar` 성공. 테스트 287개 중 287개 통과, 실패 0, 오류 0, 건너뜀 0.
- 프런트엔드 전체 `npm test` 47개 테스트 파일, 244개 테스트 통과. Node 26.13.0에서 `npm run build` 성공(정적 페이지 33개). 빌드용 장소 API 없이 생성한 결과로, 운영 장소별 정적 HTML 발행은 검증 범위 밖이다.
- 1차 전체 회귀에서 테스트 2개가 이전 Flyway 버전 및 마지막 페이지의 추가 COUNT를 기대해 실패했다. V63의 인덱스 컬럼 순서와 단일 페이지의 Hibernate SELECT 1회를 검사하도록 기대값을 갱신한 뒤 전체를 다시 실행했다.
- 새 회귀는 비공개 전환 직후 캐시 재조회, 정확한 총건수와 slice 페이지, 세 장소의 당일/다른 방문일 검증 요청을 포함한다. 운영 환경·실제 회원·외부 공급자로의 요청과 브라우저 체감 지연은 미검증이다.


재실행은 저장소 루트에서 아래 순서를 사용한다. 13429/18429는 측정 전용 루프백 포트다. 스크립트는 매 실행마다 비어 있는 컨테이너를 만들고 종료 시 그 컨테이너와 볼륨만 지운다. 실행 시 출력한 run= 경로에서 숫자별 결과 JSON/CSV, jvm.csv, pool.csv, mysql_resources.csv를 각 raw/버전/모드에 복사한 뒤 summarize.py를 실행한다.

```sh
for mode in matrix isolated pool indexes driver; do
  for version in before after; do
    set -o pipefail
    log=$(mktemp)
    bash performance/backend-optimization/run.sh "$version" "$mode" | tee "$log" || exit 1
    python3 performance/backend-optimization/archive_run.py "$(sed -n 's/^run=//p' "$log")" "$version" "$mode" --output /tmp/outpick-repeat/raw
  done
done
python3 performance/backend-optimization/summarize.py /tmp/outpick-repeat/raw /tmp/outpick-repeat/summary
```

원본 HTTP 이벤트, per-run 평균/p50/p95/p99/RPS/오류율/바이트, SQL 이벤트, 실행 계획, 데이터 분포와 수집 구간은 [원본](performance/backend-optimization/raw), [HTTP 집계](performance/backend-optimization/http_summary.csv), [SQL 집계](performance/backend-optimization/sql_summary.csv), [자원 집계](performance/backend-optimization/resource_summary.csv)에서 확인할 수 있다.
