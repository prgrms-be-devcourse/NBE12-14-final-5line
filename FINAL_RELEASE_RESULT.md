# OUTPICK 최종 출시 후보 재검증

2026-12-03 · 로컬 `develop` · 기준 HEAD `7d7c809ef4d2685ca7becceca173602913eee2e7`

**판정은 출시 보류다.** 린트 오류, 거절된 구독의 조회수 증가 경로, 장소를 가져오지 못한 정적 빌드의 성공 처리를 수정했다. 아래 해시 목록으로 구성한 후보를 검증했다. 현재 Git HEAD에는 이 후보가 들어 있지 않다. 팀의 커밋 승인과 동일 커밋에 대한 CI 결과, 두 스테이징 검증을 출시 조건으로 남긴다.

## 항목별 판정

| 항목 | 상태 | 변경 또는 후속 기준 |
| --- | --- | --- |
| F01 프런트엔드 CI | 완료 | 비교 요청 회귀 테스트의 잘못된 후행 쉼표를 제거했다. 슬로프 페이지의 효력이 없던 ESLint 예외 주석도 제거했다. 오류 0, 경고 10. 경고 6개는 이미지 렌더링, 4개는 테이블 라이브러리와 React 컴파일러 호환 안내다. |
| F02 검증·배포 후보 일치 | 부분 완료 | HEAD에서 독립 사본을 만들고 지정한 변경 48개를 올려 검증했다. 배포할 Git 커밋 및 그 SHA의 원격 CI·이미지 검증은 승인 뒤에 가능하다. |
| F03 구독·조회수 정합성 | 완료 | 공개 여부·메시지 한도·방 점유 검사를 통과하면 예약한다. Spring 단순 브로커가 구독을 처리한 뒤 조회 기록 트랜잭션이 성공해야 활성 방에 포함한다. 실패하면 예약과 세션을 정리한다. |
| F04 정적 출시 빌드 | 완료 | 설정 누락·목록 조회 실패·정상 응답의 색인 가능 장소 0개를 각각 식별해 빌드를 중단한다. CI용 루프백 자료와 실제 출시 API를 분리했다. 배포 워크플로는 최종 Nginx 이미지에서 꺼낸 파일도 게시 전에 검사한다. |
| F05 Google 탈퇴·외부 해제 | 미검증 | 공급자 실계정 및 승인된 스테이징이 필요하다. 아래 절차에서 승인·회수·복구를 확인한다. |
| F06 프록시 뒤 IP별 제한 | 미검증 | 운영과 같은 프록시 구성 및 서로 다른 두 테스트 네트워크에서 제한과 복구를 확인한다. |
| F07 누락 좌표·사진 | 추후 개선 | 공개 목록과 지도에 표시할 수 있는 장소의 모수를 구분하고 누락 항목을 원본과 대조한다. |
| F08 공개·검수 상태 | 추후 개선 | 장소 공개와 필드별 검수 완료를 따로 점검한다. 확인일·출처 없는 항목이 검증 완료로 표시되는지 API·화면에서 확인한다. |
| F09 통계 정리 상한 | 추후 개선 | 시간당 최대 10,000건 정리 후 잔여 최장 보유 기간, 유입량, 삭제량을 추적한다. |
| F10 다중 서버 확장 | 추후 개선 | 접속자 집계·티켓은 단일 서버 기준이다. 확장 전에 인스턴스를 넘는 재접속, 중복 및 TTL을 검증한다. |
| F11 예제·중복 조건 | 추후 개선 | 예제 API 소비자와 교육자료 보존 정책을 확인한다. 서로 다른 읽기 경로가 같은 장소 공개 정책을 적용하는지 계약 검사를 유지한다. |

## 재검증 결과

- 프런트엔드에서 Node 26.13.0으로 `npm run lint`, `npm run typecheck`, `npm test`, `npm run build`를 실행했다. 테스트 48개 파일, 249개 통과. 린트 규칙 완화 없이 오류 1→0, 경고 11→10. 빌드 후 검사에는 Node의 TypeScript 모듈 형식 추론 안내가 남는다.
- **WebSocket 실측**. 격리 MySQL과 실제 브로커에서 여러 탭, 장소 이동, 갑작스러운 연결 종료를 검사했다. 기존 방에 있는 소켓이 두 번째 장소를 구독해 서버에서 거절됐을 때 그 장소의 누적 건수는 **1→1**이었다. 동일 브라우저 재접속은 **3→3**이었다. 테스트 DB에서 일별 집계 쓰기를 실패시켰을 때 중복 방지 행과 일별 건수 모두 변화 0이었다. 장애를 제거한 뒤 다음 구독은 활성 1, 조회 1건 증가였다. 거절 확인은 브로커 로그와 DB 결과를 대조했다. 클라이언트가 특정 오류 프레임을 받는다는 가정은 두지 않았다.
- **빌드 실패·성공 경계**. API 주소 미설정, 정상 200·빈 목록, 503을 각각 독립 프로덕션 빌드로 실행해 세 번 모두 종료 코드 1과 해당 사유를 확인했다. CI 루프백 fixture로는 1곳이 생성됐다. 새 DB의 장소 692행 중 정적 색인 대상 **553개**에 대해 빌드 종료 시 공개 API 고유 ID, sitemap ID, 실제 상세 HTML 경로가 모두 일치했다. 사이트맵 ID를 바꾼 사본과 크기가 0인 HTML도 검증기가 각각 거절했다. 빌드 검사에 목표 건수를 고정하지 않았다.
- **공개 목록 시점**. 생성에 사용한 목록과 빌드 직후 새 API 응답의 ID 집합을 대조한다. 게시 단계에서도 다시 읽는다. API가 계속 변경되면 불일치로 빌드나 게시가 중단되며 데이터가 안정된 뒤 재실행한다. 동일 ID의 모든 설명 문구가 시점 간 동일하다는 보장은 이 검사 범위 밖이다.
- **Flyway·운영 설정**. 새 MySQL 8.4.13에 V63(공개 장소 검색 인덱스), V64(일별 조회·중복 방지 테이블)가 모두 적용됐다. 실패 이력 0건. 별도의 V62 DB에 V63·V64 두 건을 적용한 뒤 64개 마이그레이션 검증을 통과했다. 적용 전후 장소 692개의 ID 목록 해시가 일치했고 재실행 시 적용 건수는 0건이었다. 운영 Compose 프로필·SMTP 필수값, 백업 파일 권한·보존·실패 정리, Nginx HTTP 리디렉션·TLS 헤더·비공개 페이지 회수 검사가 통과했다. 두 GitHub 워크플로의 YAML과 명시적 Bash 단계 문법을 로컬에서 검사했다. 실제 GHCR·GitHub Actions·운영 AWS 시험은 수행하지 않았다.
- **성능 회귀 범위**. 워밍업 후 세 장소의 기본 상세 API를 각각 한 번 호출하고 MySQL performance_schema에서 서비스 계정의 SELECT 증가량을 측정했다. 3회 모두 **3 HTTP / 27 SELECT**로 기존 통합 감사 결과와 일치했다. 추가 방문일 가격 요청은 제외했다. 이번 변경은 거절 경로 분리를 위해 장소 구독 시 공개 여부를 예약 전과 기록 트랜잭션 안에서 확인한다. 전체 동시 부하의 p95, 최대 처리량과 50,000건 기준 성능은 이번에 다시 측정하지 않았다. 기존 원본 자료는 보존했다.

- **테스트 종료 로그**. Spring 컨텍스트와 커넥션 풀 종료 중 관리자 알림 메일 스케줄러가 DB 연결 실패를 기록했다. 운영 종료 순서에서도 발생하는지는 미검증이다. 스테이징에서 종료 직전 작업의 재처리를 확인할 항목으로 남긴다.

- **백엔드 전체**. Gradle `bootJar test build --rerun-tasks --no-build-cache` 성공. JUnit XML 53개 스위트, 테스트 294개, 실패 0, 오류 0, 건너뜀 0. BUILD SUCCESSFUL in 18m 58s. 로컬 스위트에 포함된 인증·접근 제어·검수·검색·실시간 회귀를 검사했다. 외부 공급자 조작, 실제 사용자 삭제, 최신 의존성 권고 온라인 재감사는 이 결과에 포함되지 않는다.
- **Nginx 경유 WSS**. 임시 인증서를 신뢰한 로컬 HTTPS에서 티켓 발급 후 같은 Nginx의 WSS로 STOMP 연결에 성공했다. 첫 구독에서 전체 활성 브라우저 1개·해당 장소 활성 1개를 받았다. 최종 워크플로 YAML 및 명시적 Bash 구문 검사를 통과했다.
- **산출물 식별**. JAR 안에서 V63·V64의 내용과 후보 SQL의 바이트 일치, PresenceSocket·PresenceRegistry·ViewLedger 클래스 존재를 확인했다. 이 실행에서 얻은 SHA-256은 아래와 같다. 타임스탬프 등으로 별도 실행에서 산출물 해시는 달라질 수 있다.

| 산출물 | SHA-256 |
| --- | --- |
| 실행 JAR | `067679d24d2e9a9dcd3c1f62995cd4ba2ef3e53b13eed32228d9974a4edd90de` |
| 프런트 정적 파일 트리 (2986개 파일) | `b1c9c3c9be58d293388071709bdce28ada9f583bf581a8b5dce967133b0456fc` |
| sitemap.xml | `a566d05dc5092a72b8d87b9c3327d36270309e3c77019d2d1d1cffceb870e13d` |
| 아래 변경 파일 목록 원문 | `2255f62118ecc87becca5020097d0037d72ed3d6552caaf289f17264a1756550` |

정적 트리 해시는 상대 경로 순으로 정렬하여 각 경로 UTF-8 + NUL + 해당 파일의 SHA-256 바이너리를 누적해 계산했다. 작업본의 SQL·성능 자료 원본과 운영 DB는 변경하지 않았다.

## 승인 후 develop에 포함할 범위

기준 커밋의 파일 + 아래 48개 파일의 내용이 검증 단위다. 작성 직전 원본 작업 트리는 추적 파일 변경 32개, 미추적 파일 762개였다. 후보는 추적 변경 31개와 신규 17개다. `backend/build.gradle.kts`는 **WebSocket 스타터 의존성 한 줄만** 포함한다. 같은 파일의 별도 조사 자료 Import 실행 작업 및 연관된 미추적 Java 파일은 원본 작업 트리에 보존했다.

1. **장소 검색·비교·성능 및 V63**. 페이지 응답, 조회·추천 저장소/서비스, 프런트 비교 요청·타입 변경과 관련 테스트를 묶는다.
2. **WebSocket 및 V64**. 서버 접근 정책·레지스트리·집계·전송·회귀 검사, 프런트 연결·화면, 잠금 파일·Nginx 경로를 묶는다. V64와 V63을 최종 JAR 안에서 함께 확인한다.
3. **린트와 출시 빌드 보호**. 장소 색인 로직·테스트, 오프라인 검사, 산출물 대조기, Docker 빌드와 CI·게시 워크플로를 묶는다. 한 파일에 여러 항목이 걸리면 최종 합본의 해시를 기준으로 검증한다.

후보에서 제외한 자료는 `ai-workspace/PROGRESS.md`의 다른 작업 내역, 루트의 이전 보고서 18개, `docs/` 407개, `performance/` 304개, `data-collection/` 13개, `ai-workspace/` 미추적 자료 2개 및 별도 조사 Import 명령이다. 이 자료의 삭제나 원본 결과 수정은 필요 없다. 로컬 환경설정, 인증키, 덤프, 새 테스트 DB 및 생성된 HTML·JAR는 소스 커밋 대상에서 제외한다. 후보 경로 및 파일을 대상으로 개인키·일부 토큰 형식과 리터럴 자격증명 패턴을 확인해 일치 0건이었다. 이는 모든 종류의 비밀을 탐지한다는 보증은 아니다.

승인 후 파일 단위로 선택하고 Gradle은 해당 줄만 선택한다. `git diff --cached --check` 후 아래 해시와 **스테이징된 내용**을 대조한다. 이어 동일 SHA의 프런트·백엔드 CI와 출시용 데이터 검사를 재실행한다. 추가 팀 변경이나 주소·시크릿이 필요한 실제 설정은 담당자와 확인한다. 이번 검증에서는 인덱스에 변경을 올리지 않았다.

## 스테이징 담당자 확인 절차

**F05 — 인증·회원 담당자.** 전용 공급자 테스트 계정과 등록된 스테이징 Redirect URI를 사용한다. 로그인·재로그인 후 같은 공급자 식별자가 유지되는지 확인한다. Google 탈퇴는 서명 검증된 ID 토큰의 최근 인증 시각과 현재 회원 식별자가 일치할 때만 진행되는지 본다. 해당 시각을 제공하지 않으면 탈퇴가 중단되고 회원이 유지되는 것이 기대 결과다. 별도 승인된 소모성 테스트 회원만 탈퇴시킨다. 탈퇴 후 기존 세션으로 사용자 API 접근이 거절되는지, 공급자 실제 연결 상태와 해제 작업 완료 상태가 일치하는지 확인한다. 승인된 장애 시뮬레이션은 스테이징 테스트 대역에서 진행한다. 재시작 후 재시도, 최종 실패 표시·보관 토큰 정리, 운영 담당자의 후속 조치를 확인한다. 증적에는 공급자·시각·성공 여부만 남긴다. 실제 인증키나 토큰은 기록하지 않는다.

**F06 — 인프라·인증 담당자.** 운영과 같은 외부 프록시→Nginx→백엔드 경로를 준비한다. Nginx가 전달 주소를 덮어쓰는 설정, 컨테이너의 신뢰 경계, 백엔드 직접 노출 여부를 확인한다. 서로 다른 공인 IP의 두 테스트 장치 A/B에서 유효한 CSRF 절차로 티켓을 요청한다. 격리 스테이징에 작은 테스트 한도를 설정해 A가 429에 도달해도 B는 정상 동작하는지 확인한다. 전달 헤더를 신뢰할 수 있는 경로에서만 사용하는지 점검하고 제한 창 만료 후 A의 정상 복구를 확인한다. 수집할 증적은 장치 구분값, 시각, 응답 코드, 적용된 제한 정책이다. 실 IP·쿠키는 보고서에서 제외한다.

## 재실행

- 전제는 위 기준 커밋과 아래 후보 파일, 잠금 파일에 맞춘 의존성, 테스트용 MySQL 및 Docker, JDK 25, 프런트 `.nvmrc`의 Node 버전이다.
- `backend/`에서 프로젝트 Gradle의 `test build`를 실행한다. 테스트 재사용을 배제하려면 `--rerun-tasks --no-build-cache`를 사용한다. V63/V64는 빈 테스트 DB에서 시작한 뒤 `flyway_schema_history`에서 성공 여부를 읽는다.
- `frontend/`에서 `npm ci` 후 `npm run lint`, `npm run typecheck`, `npm test`를 실행한다. 독립 CI 빌드는 `node scripts/test-static-build.mjs`다. 실제 후보는 `NEXT_PUBLIC_API_BASE_URL=/`와 격리 백엔드의 `OUTPICK_PLACE_BUILD_API_URL`을 제공한 뒤 `npm run build`한다. 최종 이미지에서 꺼낸 HTML 디렉터리를 같은 환경에서 `node scripts/verify-static-places.mjs <디렉터리>`로 검사한다.
- 배포 설정 회귀는 `infra/scripts/test-production-config.sh`, `infra/scripts/test-backup-db.sh`, `infra/scripts/test-security-proxy.sh`로 재실행한다. 공개 API가 이미 가동 중이고 빌더와 Actions 검사기 양쪽에서 접근 가능해야 출시 빌드가 성공한다.

## 후보 변경 파일 SHA-256

경로는 저장소 루트 기준이다. 목록은 전체 소스 릴리스가 아니라 기준 HEAD 대비 변경 내용이다. 백엔드 Gradle 행은 앞서 설명한 부분 선택 결과의 해시다.

```text
855fa542f68952c228aa354b17e4c6d39e4c37c06ceba753a3a17ca5687e9344  .github/workflows/frontend-ci.yml
627f465414396c12fbd5f0003ac88008ec0dd39a3bfce08fa877f93b2336dd08  .github/workflows/publish-images.yml
2d3461cb940e8f1eb13739c56aa89089d25c59dd76b6fff0b2fa17c7853ad7ee  backend/build.gradle.kts
d72b76ac576693e2f2cb018ea3137fcf285673f5be11cf7645a20191a276e7ef  backend/src/main/java/com/outpick/domain/place/dto/PlacePageResponse.java
f29436eba427e531ac5e1504fc03d162769a31ade233241685b600a3c358e04a  backend/src/main/java/com/outpick/domain/place/dto/PlaceSearchRequest.java
36bf7c6484b0b080af17648b2055c1e496ba257e47bc69574fe061449490ed42  backend/src/main/java/com/outpick/domain/place/dto/PlaceVerifiedDetailsResponse.java
42a6c8adb7d56bd2d9e5d01b245c0bbd4bd390dcfa8f70fa2bee4a1bcfece91f  backend/src/main/java/com/outpick/domain/place/repository/PlaceDetailRepository.java
e0a11343417caa8ff884f4285a8946ccefdb000684e69a1b34cfe79956d22c03  backend/src/main/java/com/outpick/domain/place/repository/PlaceSearchRepository.java
750e1fa454f924b1e7b6693a9615fdc259ae56eaaa678e4064dad590c60ffcd7  backend/src/main/java/com/outpick/domain/place/service/PlaceResearchDetailsService.java
bc550929c01f6b9a632cc5452a6389d976ac8ef5a9f1c80a308783d945bad85c  backend/src/main/java/com/outpick/domain/place/service/PlaceVerifiedDetailsService.java
1a38af6e474950c4f2367e1f31911d0fa6a69721f17db7e0351bc6006e60334c  backend/src/main/java/com/outpick/domain/place/service/RecommendationService.java
59d7850558ac8e2ec9f6d354f95050e71f1c753b2bcee6ef916d4062c6bfb366  backend/src/main/java/com/outpick/domain/presence/PresenceAccess.java
0753eabf73d95304c6d7d0b799a8c21c59319b5beaebb7408c99d276af34f408  backend/src/main/java/com/outpick/domain/presence/PresenceApi.java
7b21e5146e54e3059a1116382e875c25ec8bdf91efbe4046e73e7320333e6ad0  backend/src/main/java/com/outpick/domain/presence/PresencePublisher.java
e28d71d6c92842ad8f6fb4d00f9183b1de9d4d57289d590bec0a951a8491c328  backend/src/main/java/com/outpick/domain/presence/PresenceRegistry.java
112663181eac468ffd935cf3319954fbe6fe19e759e345d878314d4de8b2d50e  backend/src/main/java/com/outpick/domain/presence/PresenceSocket.java
513167d57091dc17d076cccd9069783d0761c50166182bc684652d972b9be42a  backend/src/main/java/com/outpick/domain/presence/ViewLedger.java
75376c3253d5ea39234274122b9a0772976d92334d960702552b33bded55a5ea  backend/src/main/java/com/outpick/global/config/SecurityConfig.java
7c3f31fd182184f516489dbc9df426fae64c8b0278ea17a07cf10ce10bb2f985  backend/src/main/resources/db/migration/V63__index_public_place_search.sql
8bf6b22cc8b9e4dffa9dc91aac2d5f289b5213ed4f2a767cf2022dbeb499ab29  backend/src/main/resources/db/migration/V64__place_daily_browser_views.sql
010a9c8ac78cf5137269f2f0d9ab60b1b7dddb644784b062835648191b712e89  backend/src/test/java/com/outpick/domain/place/PlaceDetailApiTests.java
88945b120e6ed52a66100bead429844b0d1fb7778288a5e29b663b547d3b764b  backend/src/test/java/com/outpick/domain/place/PlaceSearchApiTests.java
8a22ebb38971b9e940082130765cec995863548125df37bf628c56f67ede3615  backend/src/test/java/com/outpick/domain/place/RecommendationApiTests.java
574ff849b27a049b302adf775c53a3300a4ab8287bf02822e633796f09be4ddd  backend/src/test/java/com/outpick/domain/place/SharedPlaceMigrationTests.java
ad5cd1a4d763796ab2e40cc5eebe327fc9b2fbbbd2189edf476073f4c41385c4  backend/src/test/java/com/outpick/domain/presence/PresenceRegistryTest.java
96b10a679c333aca24046fc2f874b4546ba83b09498e9a6a2b7668b6848f1dd7  backend/src/test/java/com/outpick/domain/presence/PresenceSubscriptionTest.java
d31538467f5be761509e13c0d3bc069d2365ed6db9939253b4a2526dfe281fa5  frontend/.env.example
96f5d4e5f4eac16847897d7a716d1a1cf583cfe01cd46269b1d2d724e1cb41b5  frontend/Dockerfile
ab330264f758ba4fe4bd67c510fea43125494fa95604be76e3cc81bf0b5add06  frontend/package-lock.json
7a8dab2dd80ec758310b0d7703a3e1a259af572317afd2c8cfc6098714f89f0a  frontend/package.json
dd7027fe4c60b4b02f05d5d7dd04d2d124ccb00c7a563d6992e4699de2d4a333  frontend/scripts/docker-build.mjs
f5d8faf6b418360ded0fc31d46d4d26bedeb118a3934edb5f20d109555fdd4a8  frontend/scripts/test-static-build.mjs
c045c38c743fb53f054443bc2109a2b4ba22fefffd79e0d0b07dc92dbd50da0b  frontend/scripts/verify-static-places.mjs
0feecca5f509b0677ba940bcb74ed698f0ddbd682ef738cf7b6594b6f5db83f5  frontend/src/app/(service)/_components/ServiceHeader.tsx
24f01f36d36723771e1f2186c269b392dd44d5bdb97f9f39fb6a021125a60385  frontend/src/app/(service)/layout.tsx
c3c12e00533a1052b630a96cfdd1fa0bedf8b0917269e75b9355e366cb9f0536  frontend/src/app/(service)/places/detail/_components/PlaceDetail/PlaceDetail.tsx
a8badcbc0be21f724d0595936efb20b6a2610e755082ca0ff4824b00207f0856  frontend/src/app/(service)/places/slopes/SkiSlopes.tsx
75abf6d952ab9ea512719beadfe489ca6ecab6fc171022ec03b680d4c7695f0a  frontend/src/app/(service)/privacy/page.tsx
55fb385ce99075b7b4336b79dc2ff80085fdbf5e26192a8a0f107b835c90399e  frontend/src/domains/admin/components/AdminDashboard/AdminDashboard.tsx
73bed2eaa8fda3b06ab650328aa07d0e5cd46e79127e040a48445b64415ba64d  frontend/src/domains/place/comparison/Comparison.requests.test.tsx
40990a0a0035a7a4cf0e7f5143054a9a8de8b174651cea18eaa6d5eda45e89e8  frontend/src/domains/place/comparison/Comparison.tsx
f8f8071e1d391ec54704222b87fdf3c7df65ff2a149a577d56c8a332b9953750  frontend/src/domains/place/lib/placeIndex.test.ts
1b7887c60bf5d99e00a6d99c84ff25594e7750812eb642e719b6629d3baac769  frontend/src/domains/place/lib/placeIndex.ts
d78c81775ddc1a4fa275abb2d6dff0047dc3faab374cf9e15e1b86d2808bea99  frontend/src/domains/place/types/placeApi.type.ts
4c0aa61fa033895d3666566272cae95cc413c063e7ef42f69b0f6d77b0fdd43f  frontend/src/domains/presence/AdminPresence.tsx
0f15ec71c6ac73059f25498e0cd775c9cc28cda01c384396b6551dceefc04d06  frontend/src/domains/presence/PresenceIndicators.tsx
66c54d374468503af693ddf8f22dbbc57c8630a3b5eaf2a06a23102a9b654bde  frontend/src/domains/presence/presence.ts
b517679141a37afcf1e76a0543bb59b3e8ea7f86493efbc0192036b9d843bdc5  nginx/https.conf
```
