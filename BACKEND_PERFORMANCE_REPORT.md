# OUTPICK 백엔드 성능 분석

2026-12-03 · develop `7d7c809` · 최적화 전 측정

**먼저 개선할 기능은 비회원 기본 추천, 다음은 지도·목록의 전체 건수 계산이다.** 공통 데이터 692곳에서는 비회원 추천 HTTP p95가 25.1ms였다. 합성 데이터를 포함해 50,000곳이 되면 세 번 모두 1.1초를 넘었다. DB는 추천 10곳을 반환하기 위해 46,079행을 정렬했다. 반면 공통 데이터에서 후기 수가 1건에서 8건으로 늘어도 SQL 수는 증가하지 않았다. 조회 전략을 일괄 교체할 근거는 없다.

측정 방법, API별 원본 및 재실행 명령은 [측정 기준선](PERFORMANCE_BASELINE.md), 작업 순서와 완료 판정은 [개선 계획](PERFORMANCE_OPTIMIZATION_PLAN.md)에 있다. 서비스 소스와 서비스 DB 스키마를 변경하지 않았다.

## 구조와 요청 경로

| 경로 | 실제 구조 | 측정에서 확인한 특성 |
|---|---|---|
| 장소 탐색 | Spring MVC → 읽기 서비스 → JPA Criteria DTO projection → MySQL. 이름·ID를 보조 정렬 키로 쓰고 종목과 가격 미리보기를 IN 조회한다. Open Session in View 비활성 | 기본 20건이 SQL 4개. 지역 별칭 조회 포함 시 5개. 결과 항목 수마다 추가 요청이 발생하는 패턴은 이 경로에서 관측되지 않았다. |
| 장소 상세 | 공개·대표 ID 검사 후 기본 정보, 활동, 공지, 출처, 검증 자료 조립. 대표 이미지 등의 단건 연관은 fetch join을 쓰고 일부 컬렉션은 배치한다. Place와 PlaceActivity의 주요 연관은 LAZY | 공통 데이터의 한 스키장 기준 기본 상세 9 SQL / 17,103 B, 검증 자료 5 SQL / 14,697 B, 조사 자료 12 SQL / 2,418 B. 호출 경로 간 중복이 단건 N+1보다 우선이다. |
| 비교·종목별 안내 | 프런트엔드가 복수 장소의 기본·검증·조사 API를 합친다. 슬로프·어트랙션 하위 화면도 장소 데이터 조회를 재사용한다. | 3곳 비교는 9 HTTP, 78 SQL. 스키장 상세 데이터 왕복은 측정했고 안내도 이미지 다운로드 및 개별 어트랙션 화면의 표시 시간은 미측정이다. |
| 추천 | JdbcTemplate의 집계 CTE, 윈도 함수, 최종 LIMIT. 관심 종목, 계절, 운영 상태, 거리, 후기·즐겨찾기 수 사용. 응답의 ratingAvailable은 false | 방문자 인기 추천과 합성 회원 개인화 추천을 별도 측정했다. 계절 신호는 함께 반영되며 계절만 격리한 실험은 하지 않았다. |
| 인증·회원 | Spring Security/JWT에서 상태를 검사하고 refresh 회전은 DB에서 처리한다. 로그인 제한은 MySQL 내 독립 트랜잭션으로 카운터 갱신. 즐겨찾기·관심 종목은 회원별 조회 | 인증 포함 1 VU에서 즐겨찾기 3 SQL, 관심 종목 4 SQL, 개인화 추천 6 SQL. 가입 106.7ms, 로그인 111.8ms, 회전 17.6ms는 각 1회 기능 표본이다. 병렬 로그인 처리량으로 해석할 수 없다. |
| 관리자·자동화 | 검수 목록·집계 조회와 결정 트랜잭션 분리. 같은 후보를 수정할 때 행 잠금. 오류 제보는 회원 잠금, 요청 ID 조회, 알림 기록. 관광 데이터 비교 작업은 설정으로 활성화하고 커서·처리량 제한 사용 | 합성 관리자 빈 검수 목록 6 SQL. 같은 후보에 동시 반려 2건에서 204/409, 처리 행 1개, InnoDB 잠금 대기 1회·23ms. 측정 중 MySQL 데드락 오류 0회. 대량 대기열·승인 처리량·제보 폭주는 미측정이다. |
| 캐시·외부 I/O | 클라이언트 QueryClient의 기본 stale 30초, GC 5분. 서버 데이터 쿼리는 요청마다 실제 발생. 이메일 작업자 및 큐, 소셜 연결 해제 재시도 작업이 별도로 있다. | HTTP 클라이언트는 브라우저 쿼리 캐시를 통과하지 않는다. JVM 및 InnoDB 콜드/웜 결과를 구분했다. 실제 OAuth·관광 API·SMTP·클라우드에는 부하를 보내지 않았다. |

코드 기준 경로는 `backend/src/main/java/com/outpick/domain/` 아래의 [PlaceSearchRepository](backend/src/main/java/com/outpick/domain/place/repository/PlaceSearchRepository.java), [PlaceDetailService](backend/src/main/java/com/outpick/domain/place/service/PlaceDetailService.java), [PlaceResearchDetailsService](backend/src/main/java/com/outpick/domain/place/service/PlaceResearchDetailsService.java), [PlaceVerifiedDetailsService](backend/src/main/java/com/outpick/domain/place/service/PlaceVerifiedDetailsService.java), [RecommendationService](backend/src/main/java/com/outpick/domain/place/service/RecommendationService.java), [AdminOperatingChangeService](backend/src/main/java/com/outpick/domain/place/service/AdminOperatingChangeService.java), [PlaceReportService](backend/src/main/java/com/outpick/domain/place/service/PlaceReportService.java), [AuthRequestBudget](backend/src/main/java/com/outpick/domain/member/service/AuthRequestBudget.java), [SocialUnlinkJobs](backend/src/main/java/com/outpick/domain/member/security/SocialUnlinkJobs.java)와 [비교 화면](frontend/src/domains/place/comparison/Comparison.tsx)이다. Spring Boot 4.1.2 기반이다.

## 실측 병목과 근거

### B01 · 비회원 추천의 전역 집계 및 정렬

`RecommendationService.java:64`에서 후기·즐겨찾기 집계 후 후보별 점수와 카테고리 순위를 계산한 다음 10곳으로 제한한다. 50,000곳 단일 요청의 중앙값은 SQL 합산 1,469ms, 논리 검사 46,423행, 임시 테이블 9개다. 추천 CTE 자체의 EXPLAIN ANALYZE 최상단은 1,365ms였다. 별도로 수집한 HTTP p95는 1,211 / 1,146 / 1,201ms다. 각 지표의 관측 세션과 계측 오버헤드가 달라 SQL 시간을 HTTP 시간에 더하면 안 된다. 현재 규모에서는 같은 API의 p95가 25.1ms여서 규모별로 판단해야 한다.

### B02 · 지도·목록에서 페이지 데이터와 정확한 총건수를 모두 계산

`PlaceSearchRepository.java:61–96`. 50,000곳 목록 1페이지는 20건을 반환하지만 요청당 199,948행을 검사했다. 실제 SQL 계획에서 목록 LIMIT 단계 142ms, COUNT 67.7ms였고, 지역 조회는 각각 99.8ms와 91.5ms였다. 지도 영역은 각각 39.8ms와 55.2ms로 **총개수 계산이 페이지 조회보다 오래 걸렸다**. 동일 규모에서 종목 하나로 제한하면 두 값은 3.84ms와 1.76ms였다. 실제 사용자 지도 이동 빈도와 요청 취소율은 브라우저 세션으로 별도 측정해야 한다.

`place(publish_status,region_id,name,place_id)`은 지역이 고정된 검색에 유리하지만 지역을 지정하지 않은 전체 목록의 이름순 정렬을 그대로 지원하지 않는다. 데이터 SELECT 실행 계획에 공개 후보 중복 제거용 임시 테이블과 정렬이 있다. 종목 연결의 기존 인덱스 순서는 `(activity_type_id,environment_type,place_id)`와 `(place_id,activity_type_id)`이다. [실제 인덱스 목록](performance/backend-baseline/raw/environment.json)과 [호출 직후 확보한 실행 계획](performance/backend-baseline/raw/50000/public_sql_plans.json)을 함께 제공한다.

### B03 · 비교 화면이 장소마다 같은 상세 자료를 다시 조립

`PlaceResearchDetailsService.java:19`의 공개 여부 검사가 실제 상세 조립까지 실행한다. 이후 조사 자료를 다시 읽고, 클라이언트도 별도 기본·검증 API를 요청한다. 공통 데이터 3곳 비교에서 9번의 HTTP에 78 SQL, 40,456 B를 관측했다. 병렬 묶음 12회 중앙값 45.1ms, p95 103.2ms다. SQL 중복을 줄여도 사용자 체감 지연이 같은 비율로 줄어든다고 가정할 수 없다. 단일 SELECT의 실행 계획보다 호출 구조가 원인인 경우다.

### B04 · 검색어와 거리 조건에서 큰 후보 집합 평가

`PlaceSearchRepository.java:72,154,163`. 키워드는 이름·별칭 중간 일치, 거리는 좌표 수식과 정렬, 지도는 위경도 범위 조건을 사용한다. 측정 DB에는 공간 인덱스가 없었다. 50,000곳에서 키워드 요청당 196,884행 / SQL 100.4ms, 거리순 199,934행 / 180.5ms를 기록했다. 실제 키워드 SELECT 51.6ms와 COUNT 59.7ms, 거리순 COUNT 71.3ms를 확인했다. 거리순 데이터 SELECT는 계측 SQL 본문 길이 제한으로 실행 계획을 복원하지 못했다. 메인 쿼리의 CPU와 COUNT 비용을 분리하기 전에는 공간 인덱스 효과를 단정할 수 없다.

### B05 · 동시 요청에서 커넥션 대기가 먼저 나타남

공개 경로를 섞은 50 VU 부하에서 Hikari 활성 10, 대기 최대 32가 관측됐다. 3회 연속 대기 또는 힙 기준을 보는 보호 장치가 2.3초에 중단했다. 오류율은 0%였고 최대 힙도 전체 관측 기준 209.1/768 MiB였다. 별도 10 VU 혼합 부하에서 p95는 78.2ms지만 p99는 269.3ms였다. 풀 대기와 꼬리 지연은 확인됐고 DB CPU·I/O·풀 크기 중 어떤 요소가 최종 용량을 결정하는지는 확인되지 않았다. 이 결과로 풀을 바로 키울 수 없다.

## 미측정 영역과 최적화 보류 판단

- 후기 0·1·8건에서 SQL 4·5·5개였다. 작성자 EntityGraph와 사진 일괄 조회가 작동한다. 후기·즐겨찾기가 매우 많은 사용자의 응답 바이트와 메모리 비용은 아직 평가하지 않았다.
- 이미 존재하는 잠금은 중복 검수 및 토큰 재사용을 막는다. 동일 후보에 대한 충돌 응답은 정상이다. 확인된 1회 잠금 대기로 잠금 제거를 제안하지 않는다.
- 자동 갱신의 외부 호출 지연, 재시도 누적, 대량 검수 큐, 메일·소셜 작업의 장애 처리량은 외부 서비스와 분리한 대역 시험이 필요하다. JWT/회전 부하 자체로 실제 OAuth 공급자 처리량을 추정할 수 없다.
- 1초마다 샘플한 애플리케이션 프로세스 CPU와 힙·GC·풀 지표를 확보했다. DB 컨테이너 CPU·스토리지 지연과 네트워크 송신량은 별도 측정하지 않았다. 응답 크기는 HTTP 본문 바이트다.
- 테스트 전용 계정·공통 시드의 분포와 실제 회원 분포가 다르다. 보안 필터가 있는 상태로 시험했고 운영 목표나 EC2/RDS의 지속 처리 용량은 판정하지 않았다.
