# OUTPICK 실시간 브라우저 및 장소 조회 통계

## 화면에서 달라진 점

홈 헤더 오른쪽에는 녹색 점과 현재 활성 브라우저 수가 표시된다. 장소 상세에서는 제목 근처에 현재 이 장소를 보는 브라우저 수를 표시하고 그 아래에 오늘 조회수, 누적 조회수, 즐겨찾기를 나란히 둔다. 숫자는 서버 응답에서 읽는다. 375px에서는 헤더 문구를 줄였고 실제 가로 너비는 375px였다. 1440px에서도 가로 넘침이 없었다. 연결이 끊기면 이전 실시간 숫자는 숨겨진다.

- [모바일 홈](performance/realtime/results/home-375.png) · [모바일 장소 상세](performance/realtime/results/place-375.png)
- [데스크톱 홈](performance/realtime/results/home-1440.png) · [데스크톱 장소 상세](performance/realtime/results/place-1440.png)

관리자 운영 현황에는 활성 브라우저, 연결 수, 오늘·누적 조회, 현재 많이 보는 공개 장소가 나온다. 일반 공개 화면에 운영자 전용 통계나 식별자는 전달하지 않는다.

## 숫자를 읽는 기준

자신을 포함한다. 같은 브라우저로 같은 장소를 여러 탭에서 열어도 현재 인원은 하나다. 서로 다른 장소를 열면 각 장소에 한 번씩 집계되고 전체 브라우저 수는 하나다. 회원 로그인 여부는 집계 기준에 영향을 주지 않는다. 여러 기기·프로필 또는 쿠키 초기화를 거친 동일 인물은 별도로 집계될 수 있다.

오늘 조회는 한국 시간 하루에 브라우저·장소 조합당 1회다. 누적은 이 기능 적용 이후의 일별 합이다. 과거 추정치로 채우지 않았다. 즐겨찾기는 기존 저장 데이터다. 현재 인원은 메모리에서 만료되고, 이미 기록한 일별·누적 조회는 재시작 후에도 유지된다.

## 검증 결과

- 실제 STOMP 연결 1·10·50·100·200·500개에서 기대 인원과 관측 인원이 모든 단계에서 일치했다. 500개 단계에서 CONNECTED까지 p95 83ms, 첫 장소 통계 수신까지 p95 1,146ms였다. 별도 시험에서 50개 연결을 한 장소에 120초간 유지했고 12회 표본 모두 정상이다.
- 탭 중복, 장소 이동, 재방문, 새로고침, 강제 연결 종료, 만료를 확인했다. 90초 만료 시나리오에서 인원 변화는 89.1초 후 관측됐다. 테스트 시작 시점과 마지막 heartbeat 시점 간 차이가 있다.
- 실제 Chromium에서 네트워크 단절 시 오래된 숫자가 사라졌다. 네트워크 복구 이후 375px에서 918ms, 1440px에서 768ms 내 표시가 돌아왔다. 별도 모바일 시험에서 백엔드 프로세스를 재시작한 뒤 네트워크를 복구했을 때 1,237ms 후 통계가 표시됐고 새로고침으로 조회가 늘지 않았다.
- 로컬 임시 TLS 인증서를 신뢰하도록 설정한 클라이언트가 프로젝트의 실제 Nginx HTTPS 설정을 거쳐 접속권을 발급받고 WSS로 전체·장소 통계를 모두 수신했다. [실측 결과](performance/realtime/results/wss.json) · [재실행 도구](performance/realtime/test-wss.sh)
- 관리자 통계 HTTP 결과는 비회원 401, 일반 회원 403, 관리자 200, 로그아웃 후 401이었다. 격리 DB에서 공개 장소를 비공개로 전환하자 기존 구독은 6.9초 후 숫자를 지웠고 새 구독은 거절됐으며 조회가 추가되지 않았다.
- 장소 목록·비회원 추천·장소 상세 HTTP 780회(준비 요청 포함)에서 오류 0건. 원래 측정의 장소 5만 건, 복합 비교 시나리오, 장시간 부하는 이번에 반복하지 않았다. 시간 차이로 개선율을 주장할 수 없는 이유는 [HTTP 비교 보고서](WEBSOCKET_PERFORMANCE_COMPARISON.md)에 적었다.
- 프런트엔드 전체 테스트 244개 통과, Next.js 프로덕션 빌드 성공. 백엔드 실행 JAR 빌드 성공. 백엔드 전체 테스트 290개 중 290개 통과, 0개 건너뜀, 실패·오류 0개. [회귀 집계](performance/realtime/results/regression.json)

## 구현 및 문제 해결

| 변경 영역 | 주요 파일 | 역할 |
|---|---|---|
| 연결·인가 | `backend/src/main/java/com/outpick/domain/presence/{PresenceAccess,PresenceSocket,PresenceApi}.java`, `SecurityConfig.java`, `backend/build.gradle.kts` | 익명·회원 공통 접속권, 출처 제한, STOMP 구독 경계, 기존 관리자 인증 연계 |
| 현재 인원·영속 통계 | 같은 패키지의 `PresenceRegistry.java`, `PresencePublisher.java`, `ViewLedger.java`, `V64__place_daily_browser_views.sql` | 연결별 만료, 장소 전환, 일별 고유 집계·조회, 변경 전파 |
| 화면·접속 수명 | `frontend/src/domains/presence/{presence.ts,PresenceIndicators.tsx,AdminPresence.tsx}`, 서비스 레이아웃·헤더·PlaceDetail·AdminDashboard·개인정보처리방침, frontend package/lock 파일 | 공유 소켓과 구독 변경, 가시성·단절 처리, 홈·상세·관리자 표시 |
| 프록시·검증 | `nginx/https.conf`, `PresenceRegistryTest.java`, `SharedPlaceMigrationTests.java`, `performance/realtime/` | Upgrade, 연결 수명 검증, 스키마 검사, 측정 재실행 |

같은 브라우저의 탭을 소켓 개수로 세면 숫자가 부풀기 때문에 전체·장소별로 브라우저를 묶었다. 늦게 도착한 종료 이벤트는 해당 연결만 제거한다. 일별 증가에는 MySQL 고유 키와 트랜잭션을 사용해 재접속 중복 증가를 막았다. heartbeat는 DB에 쓰지 않는다. 브로커용 타이머와 주기 집계용 타이머를 분리해 다른 Spring 예약 작업과 빈 선택이 충돌하지 않도록 했다.

자세한 설계와 시퀀스 다이어그램은 [설계 문서](REALTIME_ANALYTICS_DESIGN.md), 단계별 측정은 [부하 시험](WEBSOCKET_LOAD_TEST_RESULT.md), 원본 표본과 화면은 [결과 디렉터리](performance/realtime/results/)에 있다. 재실행 도구는 [run-local.sh](performance/realtime/run-local.sh)다.

## 운영 전 확인

1. 운영 WSS 및 프록시 체인, 실제 Origin, Secure 쿠키, 프록시 뒤 클라이언트 IP 기준 접속권 제한을 확인한다. 실제 운영 환경은 미검증이다.
2. 서버 한 대를 대상으로 했다. 여러 대로 확장할 때는 서버 간 브로커·공유 접속 상태와 장애 만료를 먼저 설계한다.
3. 서버 재시작 시험은 동일한 서명 키를 사용했다. 로컬에서 키를 비워 매번 생성하거나 운영에서 키를 교체하면 브라우저가 새로 인식될 수 있다.
4. 수시간 이상 연결 유지, 저속 회선, 실제 Safari에서 첫 방문과 동시에 여러 탭을 여는 경우, 장기간 조회 영수증 정리 속도는 추가 확인 대상이다. 오늘 조회와 누적 조회는 사용자 신원 및 과거 방문의 증명이 아니다.
5. V64는 집계 전용 테이블 두 개를 추가한다. 배포를 되돌릴 경우 앱만 이전 버전으로 전환하고 테이블은 보존한다. 데이터 삭제 없이 원래 앱을 실행할 수 있다.

포트폴리오에 쓸 수 있는 범위는 “브라우저 중복을 제거한 장소별 실시간 통계를 구현하고, 격리 환경에서 동시 연결 500개까지 인원 일치를 확인했다”이다.
