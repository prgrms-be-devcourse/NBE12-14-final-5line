# 시스템 아키텍처

기준은 2026-12-03 로컬 출시 후보다. 아래 배포도는 저장소에 선언된 경로를 나타낸다. 운영 AWS의 실제 네트워크, 인스턴스 수와 저장소 정책은 이번 조사 범위 밖이다.

## 실행 구조

```mermaid
flowchart LR
  U[브라우저] -->|HTTPS| N[Nginx]
  N -->|HTML JS 이미지| F[Next.js 정적 export]
  N -->|REST 및 SSE| B[Spring Boot 애플리케이션]
  N -->|WSS 업그레이드| W[STOMP 브로커와 활성 브라우저 집계]
  W -->|조회 영수증과 일별 통계| D[(MySQL)]
  B -->|JPA 및 SQL| D
  B -->|로그인 및 연결 해제| O[Google · Kakao · Naver]
  B -->|수집 및 변경 대조| A[TourAPI 등 외부 자료]
  B -->|알림 · 복구| M[SMTP]
  U -->|지도 SDK와 길찾기| K[카카오맵]
```

프런트는 페이지 탐색, 지도 상태, 비교 조건과 인증 복귀 경로를 관리한다. 서버는 공개 여부, 대표 장소 ID, 검증된 가격, 회원 권한에 대한 최종 결정을 내린다. REST, 사용자별 알림 SSE, 공개 통계 STOMP는 목적과 권한 경계가 다르다. STOMP 브로커와 HTTP 서버는 같은 JVM에서 실행한다.

## 주요 읽기 경로

| 사용자 동작 | 서버가 확인하는 것 | 화면까지 전달되는 결과 |
| --- | --- | --- |
| 지도에서 지역·종목 선택 | 공개 종목, 지도 경계, 지역 별칭, 검색·정렬 조건 | 목록과 마커가 공유하는 장소 ID, 페이징 |
| 장소 상세 열기 | 별칭 → 대표 ID 해석, 공개 여부, 당일 기준 검증 항목 | 이용시간·요금·출처. 비어 있는 금액을 무료로 바꾸지 않는다 |
| 같은 종목 2~3곳 비교 | 각 장소의 공개 상세 응답과 서버 가격 기준일 | 같은 방문일과 단위의 요금만 비교. 다른 방문일이면 검증 가격을 추가 조회 |
| 관심 종목 추천 | 개인화 후보 필터, 거리·평점·운영·인기도, 결측 가중치 재정규화 | 종목 다양성을 고려한 순서와 추천 이유 |
| 장소 오류 제보 | 인증 회원, 요청 식별자, 중복 제출 여부 | 한 제보로 접수 후 관리자 검수 대기 |

## 인증 시퀀스

```mermaid
sequenceDiagram
  actor U as 브라우저
  participant A as 인증 API
  participant D as MySQL
  U->>A: CSRF 준비 후 이메일 로그인
  A->>D: 회원 조회 및 비밀번호 검증
  A->>D: 리프레시 토큰 해시와 계열 저장
  A-->>U: 접근 JWT 및 갱신 쿠키
  U->>A: 보호 API 요청
  A->>D: 회원 상태와 인증 버전 확인
  U->>A: 접근 만료 후 refresh
  A->>D: 이전 토큰 잠금 조회 및 폐기 후 후속 토큰 저장
  A-->>U: 교체된 쿠키
  U->>A: 로그아웃
  A->>D: 인증 버전 변경 및 토큰 폐기
  A-->>U: 쿠키 제거
```

만료 전 폐기된 리프레시 토큰이 다시 제출되면 해당 계열을 폐기하고 조건에 따라 회원의 인증 버전도 올린다. JWT 서명만으로 장기 접근을 허용할 때보다 조회 비용이 들지만, 탈퇴·로그아웃 이후 접근을 끊을 수 있다. 쿠키 기반 변경 요청에는 CSRF 보호가 별도로 적용된다.

```mermaid
sequenceDiagram
  actor U as 브라우저
  participant A as Spring Security OAuth2 Client
  participant P as 소셜 공급자
  participant D as 회원 저장소
  U->>A: 공급자 선택 및 내부 복귀 경로
  A->>A: 세션 안에 state별 인증 요청 저장
  A-->>U: 공급자 인증 화면으로 이동
  U->>P: 인증 및 동의
  P-->>U: 코드와 state를 담은 콜백
  U->>A: 콜백 전달
  A->>A: 해당 공급자의 state 한 번 소비
  A->>P: 코드 교환 및 공급자 사용자 확인
  A->>A: OIDC 사용 시 서명·issuer·audience·nonce·만료 확인
  A->>D: 공급자와 subject로 기존 회원 확인 또는 일반 회원 생성
  A-->>U: 기존 JWT 쿠키 발급 후 내부 경로 복귀
```

Google·Naver는 OIDC 검증을, Kakao는 허용된 프로필과 공급자 ID를 사용한다. 이메일 문자열로 기존 계정을 자동 연결하지 않는다. 로그인 성공과 민감 작업의 최근 본인확인은 별도 판단이다. 다중 탭은 state별 최대 8개·5분 보관으로 분리한다.

## 실시간 통계

```mermaid
sequenceDiagram
  participant T as 브라우저 탭
  participant H as HTTP 인증 경계
  participant S as STOMP와 레지스트리
  participant D as MySQL
  T->>H: POST /api/v1/presence/ticket 및 CSRF
  H-->>T: 브라우저 쿠키와 30초 일회용 접속권
  T->>S: CONNECT 및 접속권 소비
  T->>S: 공개 장소 토픽 SUBSCRIBE
  S->>S: 목적지·공개 여부 검사 및 구독 예약
  alt 브로커가 거절
    S->>S: 예약 정리
  else 브로커 수락
    S->>D: 공개 여부 재확인 및 일별 영수증·합계 트랜잭션
    alt 저장 성공
      S-->>T: 활성 인원과 집계 전송
    else 저장 실패
      S->>S: 실패한 구독과 예약 정리
    end
  end
  loop 활성 탭 기본 30초 간격
    T->>S: 앱 heartbeat
  end
  S->>S: 연결 종료 또는 90초 TTL 경과 시 활성 상태 제거
```

소켓은 `/ws`, 공개 구독은 `/topic/presence/global`과 `/topic/presence/places/{id}`다. 전송 계층 heartbeat(10초)와 활성 화면 heartbeat는 독립적이다. 같은 브라우저의 여러 탭은 활성 브라우저 하나로 센다. 오늘 조회수는 한국 날짜·장소별 고유 브라우저 수, 누적은 일별 합계다. 쿠키 삭제·기기 변경은 이 지표의 한계다.

## 수집·검수·공개

```mermaid
flowchart LR
  S[TourAPI 및 검수 파일] --> I[수집 기록 · 원본 식별자]
  I --> C[신규 후보 또는 변경 후보]
  C --> A[운영자 원문 대조]
  A -->|반려| R[사유 · 처리 이력]
  A -->|공식 근거 · 확인일 · 버전 검사| V[항목별 승인]
  V --> Q[공개 및 검증 기간 필터]
  Q --> UI[탐색 · 상세 · 비교]
  V -->|기한 도래 또는 원문 변경| C
```

운영 변경 승인은 현재 값과 후보 이전 값이 맞아야 한다. 이미 처리되었거나 값이 바뀐 후보에는 충돌로 응답한다. 원문 요금이 바뀌면 기존 요금을 재검수로 보내고 구조화 요금을 별도로 승인한다. 수집일, 대조일, 검증일, 적용 기간을 한 날짜로 대신할 수 없다.

## 캐시와 인덱스

익명·좌표 없음 추천만 카테고리와 현재 계절로 묶어 프로세스별 최대 32개 키에 60초간 보관한다. 저장 대상은 상위 후보 ID 30개와 인기도 정규화 분모다. 응답 전 공개 상태를 다시 읽는다. 당일 비교는 상세 응답의 `priceDate`가 맞으면 가격을 재사용한다. 검색은 V63 복합 인덱스와 마지막 페이지 판정으로 불필요한 COUNT를 줄인다. 지도처럼 정확한 총건수를 사용하는 화면은 별도 정책을 유지한다.

## CI/CD와 실행 경계

```mermaid
flowchart LR
  P[develop 또는 main 대상 변경] --> C1[프런트 CI · lint 타입 테스트 정적 빌드]
  P --> C2[백엔드 CI · Gradle 및 격리 MySQL]
  M[릴리스 워크플로] --> G[GHCR 이미지 digest]
  M --> I[AWS OIDC 역할]
  G --> E[SSM을 통한 EC2 Compose 갱신]
  I --> E
  E --> H[배포 상태 확인]
  H --> R[GitHub Release]
```

CI의 루프백 fixture 빌드와 공개 API 기반 출시 빌드는 구분된다. 출시 시 설정 누락, 503, 색인 장소 0건은 각기 다른 실패 사유다. API·사이트맵·HTML의 ID 집합을 대조하며, 비공개 페이지는 프록시 공개 검사도 거친다. 검증된 파일과 배포 이미지의 실제 일치는 배포 파이프라인에서 다시 확인해야 한다.

**코드와 검증 근거** — `SecurityConfig.java`, `AuthTokenService.java`, `SocialLogin.java`, `PresenceSocket.java`, `PresenceRegistry.java`, `ViewLedger.java`, `RecommendationService.java`, `PlaceResearchDetailsService.java`, `backend/docs/place-operating-info.md`, `nginx/https.conf`, `compose.deploy.yaml`, `.github/workflows/publish-images.yml`. 단계별 실측은 [프로젝트 성과](PROJECT_ACHIEVEMENTS.md)에 있다.
