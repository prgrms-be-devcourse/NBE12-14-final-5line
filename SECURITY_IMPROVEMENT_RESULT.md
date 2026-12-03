# OUTPICK 보안 개선 결과

2026-12-02 · 로컬 작업본 · SECURITY_AUDIT_REPORT.md의 01–13을 기준으로 점검

## 출시 판단

13개 항목에 코드 또는 운영 통제 변경을 적용했다. 실제 배포 승인 전에는 특히 **복구 메일의 최종 수신 및 장애 경보, 기존 후기 사진·공유 카드의 외부 캐시 제거, 암호화 백업 복원**을 확인해야 한다. 운영 계정, 실제 회원 사진, 운영 DB 및 AWS 설정에는 접근하지 않았다.

아래의 **완료**는 명시한 로컬 범위에서 구현과 회귀 검증이 끝났다는 뜻이다. **부분 완료**는 로컬 보호 기능을 적용했지만 해당 항목의 최종 효과를 확인하려면 외부 전달망이나 운영 인프라가 필요하다는 뜻이다. 수정 전 근거는 기존 감사, 변경 전 코드·설정, 파일 권한과 의존성 감사 기록이다. 모든 항목을 구버전 서버에서 동적으로 재현한 것은 아니다.

## 항목별 결과

| 항목 | 수정 전 근거 및 문제 | 변경 및 주요 파일 | 회귀 검증과 남은 한계 | 상태 |
|---|---|---|---|---|
| 01 재설정 토큰 | 확인 성공 시 사용한 토큰 한 행만 소진했다. 같은 계정에 먼저 발급한 다른 링크가 남았다. | 발급·확정 시 회원 행을 먼저 잠근다. 확정 시 토큰을 잠금 재조회하고 비밀번호 변경·기존 인증 버전 폐기·해당 계정 미사용 토큰 전체 소진을 한 트랜잭션으로 처리한다. `PasswordResetService`, `MemberRepository`, `PasswordResetTokenRepository` | `PasswordResetFlowTests`에서 독립적으로 발급한 두 링크의 동시 제출, 소진된 링크 재사용, 만료, 이전 인증으로 접근 거절을 검사한다. | 완료 |
| 02 후기 이미지 | 검사용 이미지 디코딩 후 업로드 원본 바이트를 그대로 저장·공개했다. | 신규 JPEG·PNG는 EXIF 방향을 반영해 새 픽셀 버퍼에 그린 뒤 재인코딩한다. V55 플래그가 없는 기존 사진도 공개 응답을 만들 때 같은 처리를 한다. 기존 ID와 후기 연결을 보존한다. `ReviewPhotoService`, `PhotoOrientation`, `ReviewPhotoStore`, `V55__identify_sanitized_review_images.sql` | `LegacyPhotoPrivacyTests`의 합성 JPEG/PNG로 EXIF·텍스트 제거, JPEG 회전 후 크기, PNG 크기를 검사했다. `ReviewApiTests`에서 업로드·조회 경로를 검사한다. 이미 내려받은 사본은 회수할 수 없다. 이전 CDN 사본 제거와 원본 보관 기한 결정이 남았다. | 부분 완료 |
| 03 운영 기동 | 알려진 개발용 계정 식별자와 암호만 확인해서 일반 회원도 운영 부팅을 중단시킬 수 있었다. | 관리자 역할에 해당하는 계정에만 기본 비밀번호 검사를 수행한다. 기존 일반 회원을 변경하지 않는다. `ProductionAdminGuard` | `ProductionAdminGuardTests`로 같은 식별자의 일반 회원은 기동 검사를 통과하고 기본 암호를 쓰는 관리자는 거절되는지 검사한다. 기존 관리자 API 인가 테스트는 별도로 유지했다. | 완료 |
| 04 복구 메일 | 운영 Compose에 필수 SMTP 전달이 없었고 실제 발송 실패를 접수 성공과 구분하기 어려웠다. | SMTP 호스트·인증·발신 주소를 필수화하고 STARTTLS·인증서 이름 검사·연결/읽기/쓰기 제한 시간을 설정했다. 발송 성공·실패·포화를 집계하고 실패 로그에는 예외 종류만 기록한다. `compose.deploy.yaml`, `application-prod.yaml`, `.env.example`, `PasswordResetDelivery`, `infra/deploy.md` | `test-production-config.sh`로 기본·HTTPS 구성 모두 필수값 누락 시 실패함을 확인했다. `PasswordResetDeliveryTests`에서 발송 오류 계수를 확인했다. SMTP 수락과 받은편지함 도착은 다르며 실발송·경보 수신은 미검증이다. | 부분 완료 |
| 05 장소 오류 제보 | 기존 경로는 재시도할 때마다 신청을 새로 저장했다. | 회원별 요청 UUID, 고유 키, 트랜잭션 잠금, 대기 중 동일 내용 중복 제거, 시간당 신규 접수 제한을 적용했다. 같은 키·같은 내용은 이전 접수 번호를 반환하고 키를 다른 내용에 쓰면 409를 반환한다. `PlaceReportController/Service/Repository`, `V56__identify_place_report_requests.sql`, `placeReportApi.ts`, `PlaceReportForm.tsx` | `PlaceReportApiTests`에서 동시 재전송 후 접수 1건과 충돌 응답을 검사한다. 기존 클라이언트가 요청 키를 생략해도 대기 중 중복은 방지한다. | 완료 |
| 06 HTTPS·인증 쿠키 | 기본 배포 구성에서 평문 API로 연결할 수 있었고 Secure 쿠키를 강제하지 않았다. | HTTP는 인증서 챌린지와 고정 HTTPS 호스트로의 308 이동만 제공한다. 운영 프로필과 두 Compose 구성 모두 Secure 쿠키를 사용한다. `nginx/default.conf`, `nginx/https.conf`, `application-prod.yaml`, `compose.deploy.yaml` | 로컬 Nginx에서 HTTP, ACME, HTTPS 응답을 확인했다. `JwtAuthFlowTests`에서 두 인증 쿠키의 Secure·HttpOnly·SameSite, 회전·로그아웃·동시 갱신 및 CSRF를 검사한다. 운영 진입점과 인증서 갱신은 출시 점검 대상이다. | 완료 |
| 07 로그인 제한 | 계정·주소 조합에 묶인 단일 프로세스의 실패 횟수에 의존했다. | 비밀번호 연산 전 계정과 IP에 독립 예산을 둔다. 로그인과 복구를 분리하고 MySQL의 UTC 시각·원자적 갱신으로 인스턴스 간 한도를 공유한다. 기본 15분당 계정 20회, IP 100회이며 기존 조합별 실패 제한도 유지한다. `AuthRequestBudget`, `LoginAttemptLimiter`, `AuthController`, `PasswordResetController`, `V57__share_auth_request_windows.sql` | `LoginAttemptLimiterTests`, `PasswordResetFlowTests`에서 독립 키, 서로 다른 두 제한기 인스턴스의 동일 DB 예산을 검사한다. 운영 프록시 체인과 공용 IP 환경의 정상 차단률은 별도로 측정한다. | 완료 |
| 08 브라우저 보안 헤더 | 정적 HTML은 API 보안 헤더 적용 범위 밖이었다. | HTTPS에 HSTS, nosniff, 클릭재킹 방지, Referrer-Policy, Permissions-Policy와 기본 CSP를 설정했다. `nginx/https.conf`, `infra/scripts/test-security-proxy.sh` | 로컬 TLS 응답의 헤더를 검사하고 탐색 페이지에 같은 CSP를 적용한 Chrome에서 지도 SDK·카카오 타일 리소스 17건·이미지 로딩과 CSP 위반 0건을 관찰했다. CSP는 frame·object·base·form을 제한하며 스크립트/이미지 전체 도메인 허용목록은 강제하지 않는다. | 완료 |
| 09 DB 백업 | 기존 로컬 덤프의 권한이 0644였다. | 파일 내용을 열지 않고 0600으로 조정했다. 새 백업은 전용 0700 디렉터리, 0600 임시 파일, 덤프·압축 성공 후 원자적 이동, 성공 시에만 30일 지난 자체 백업 정리를 사용한다. `infra/scripts/backup-db.sh`, `infra/deploy.md` | `test-backup-db.sh`로 합성 내용, 권한, 만료, 실패 시 이전 백업 보존과 임시 파일 제거를 검사했다. 서버 타이머·볼륨 암호화·분리 보관·실복원은 운영 확인이 필요하다. | 부분 완료 |
| 10 관리자 검수 충돌 | 승인 시 행 잠금은 있었지만 검토한 시점의 내용과 최신 행이 같은지 확인하지 않았다. | 가격·상세사실의 값, 출처, 적용기간, 검수 상태를 포함해 내용 버전을 산출한다. 화면이 본 버전을 승인 요청에 담고, 서버가 권한 검사와 행 잠금 후 대조한다. 불일치 시 409로 종료한다. `V54__version_place_evidence.sql`, `AdminEvidenceService`, 검수 DTO·컨트롤러, `adminApi.ts`, `AdminPlaceEvidence.tsx` | `AdminPlaceApiTests`, `AdminOperatingChangeApiTests`, `AdminEditing.test.tsx`에서 승인·검수 조건·오래된 버전 거절·화면 요청을 확인한다. 이전 관리자 화면은 새로고침해야 한다. | 완료 |
| 11 계정 복구 응답 시간 | 등록 계정에만 SMTP 전송이 요청 스레드에서 수행됐다. | 계정 존재 조회부터 발송까지 별도 작업자로 이동했다. 같은 형식의 주소는 등록 여부에 관계없이 동일한 접수 경로를 통과한다. 작업자 2개, 대기열 128개, 포화 시 공통 503으로 과부하를 제한한다. `PasswordResetController`, `PasswordResetDelivery` | `PasswordResetDeliveryTests`에서 SMTP가 대기 중이어도 다른 요청을 접수하는지, 발송 실패 집계가 동작하는지 확인한다. `PasswordResetFlowTests`에서 등록·미등록의 응답 계약을 확인한다. 202는 발송 보증이 아니다. 프로세스 강제 종료 시 대기 작업이 소실될 수 있고 운영 응답 시간 분포는 측정하지 않았다. | 부분 완료 |
| 12 프런트 의존성 | 감사 기준 개발 도구 의존 트리에서 Critical 1, Moderate 9개의 영향 패키지 항목이 보고됐다. | ESLint 도구 체인과 npm 잠금 파일을 갱신하고 호환되는 문법 정리를 적용했다. `frontend/package.json`, `frontend/package-lock.json`, 린트 영향 TSX 5개 | Node 26.13.0에서 전체 및 운영 의존성 감사 모두 알려진 권고 0건. 46개 테스트 파일 238개 통과, 정적 프로덕션 빌드 성공. 린트 오류 0, 경고 8개. 감사 시점과 도구 범위에 한정한 결과다. | 완료 |
| 13 비공개 장소 정적 페이지 | 정적 내보내기 후 API에서 공개를 철회해도 HTML·OG·Next 데이터와 사이트맵이 남았다. | Nginx가 보호 경로마다 요청한 원래 ID의 현재 공개 상태를 백엔드에서 확인한다. 공개 카테고리·종목 조건, 데모 제외, 별칭 제외를 적용하고 원본 HTML과 Next 데이터에 같은 관문을 둔다. 사이트맵은 같은 조건으로 실시간 생성한다. `PlaceSitemapController`, `PlaceSearchRepository`, `SecurityConfig`, `nginx/https.conf` | `PlaceSearchApiTests`로 공개 철회 전후를 확인한다. `test-security-proxy.sh`에서 기존 HTML·직접 index.html·Next 데이터가 철회 후 404이고 기존 정보가 응답에 없는지 검사했다. 새 공개 장소의 미생성 HTML은 동적 상세 화면으로 이동한다. 메신저·CDN 기존 사본 무효화는 외부 검증 대상이다. | 부분 완료 |

## 검증 기록

- 격리 테스트는 MySQL Testcontainers와 합성 회원·장소·사진을 사용했다. 테스트 DB의 Flyway 초기화와 실제 운영 DB 업그레이드는 서로 다른 검증이다.
- 백엔드 최종 전체 테스트와 bootJar 빌드가 8분 12초에 성공했다. JUnit 결과 파일 47개 기준으로 261개 테스트가 통과했고 실패·오류·건너뜀은 각각 0개였다.
- 변경 전 Git 기준의 두 Compose 파일을 임시 경로에 추출해 같은 운영 설정 검사를 실행했다. 기본 구성에서 Secure 쿠키 환경변수 검사에 실패했으며 필수 SMTP 네 값 역시 백엔드 컨테이너 전달 목록에 없었다. 수정 후 두 구성에서 합성값만 사용한 검사가 통과했다.
- 비로그인 홈·탐색 헤더는 로컬 Chrome에서 320·375·768·1440px로 검증했다. 각 화면에서 로그인·회원가입이 같은 줄에 표시됐고, 가로 넘침 없이 탐색 쿼리 복귀 주소를 보존했다.
- 프런트는 기존 의존성 설치 상태를 덮어쓰지 않도록 로컬 임시 복사본에서 잠금 파일 기준으로 검사했다. 로컬 읽기 전용 장소 API로 빌드했다. 프런트 테스트 46개 파일의 238개 테스트가 통과했고 프로덕션 빌드가 정적 페이지 584개를 생성했다. ESLint는 오류 0개·경고 8개, npm 의존성 재감사는 전체·운영 범위 모두 알려진 권고 0건이었다.
- 독립 검증은 `bash infra/scripts/test-production-config.sh`, `bash infra/scripts/test-security-proxy.sh`, `bash infra/scripts/test-backup-db.sh`로 재실행한다. TLS 테스트는 일회용 인증서와 루프백 포트를 사용한다.
- 린트에 맞춘 기존 파일은 `PlaceExplorer.tsx`, `OperatingScheduleTable.tsx`, `AuthScreens.tsx`, `ProtectedPage.tsx`, `HomeRecommendations.tsx`이다. 인증 헤더 UI와 이전 디자인 작업은 보안 13건의 실적으로 합산하지 않았다.

## 마이그레이션과 복구

1. 배포 전 암호화된 DB 스냅샷과 백업을 확보한다. 격리된 복원본에서 V54–V57을 적용하고 Flyway 검증, 기존 회원·후기·장소·즐겨찾기 건수, 이미지와 검수 API를 비교한다. V54의 뷰 생성 권한과 V55 이미지 테이블의 변경 잠금 시간도 확인한다.
2. 네 변경은 뷰·플래그·신규 테이블 추가다. 기존 앱과 새 서버가 섞이는 동안에는 구버전이 후기 원본·철회된 HTML을 제공할 수 있다. 보호 경로를 일시 중단하거나 정비 창에 서버·정적 번들·Nginx를 함께 전환한다.
3. 문제 발생 시 신규 접수·검수 작업을 일시 중단하고 호환되는 앱 버전으로 복귀한다. 추가한 테이블이나 Flyway 이력을 운영 중 삭제하지 않는다. 원본 사진과 정적 장소 응답을 허용하던 구버전 공개 경로는 계속 차단한다. 데이터 복원이 필요하면 새 접수를 기록·보존하고 격리 복원본에서 먼저 대조한다.

## 운영 확인 체크리스트

- [ ] 실제 발신자·SMTP 인증서·TLS·받은편지함 도착과 재설정 성공을 합성 운영 계정으로 확인한다. 실패 및 포화 지표를 수신할 운영 경보와 담당자를 지정한다. 재시작 중에도 발송 보장이 필요하면 내구성 큐를 도입한다.
- [ ] 외부 진입점 전체에서 HTTP→HTTPS, 두 쿠키와 보안 헤더, ACME 갱신, 백엔드 포트 직접 접근 차단 및 실제 프록시의 클라이언트 IP 전달을 확인한다.
- [ ] 암호화 백업 스케줄·권한·저장 위치·30일 만료를 점검하고 격리 복원으로 복구 시간과 무결성을 기록한다. 기존 수동 덤프와 사본도 보존 정책에 포함한다.
- [ ] 후기 사진과 비공개 장소에 대한 CDN 캐시를 무효화한다. 장소 정적 경로 및 사이트맵에서 원본 가시성 검사를 우회하지 못하도록 설정한다. 운영 메신저의 기존 미리보기 만료 절차와 재공개 후 콘텐츠 갱신도 확인한다.
- [ ] 정상 사용자의 429 비율, 큐 포화·발송 실패, 사진 재인코딩 부하, 정적 페이지 공개 확인에 따른 DB 지연을 운영 규모에서 측정한다. 카카오 지도·외부 이미지의 실제 서비스 도메인 허용 여부도 확인한다.
