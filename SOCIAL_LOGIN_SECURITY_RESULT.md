# OUTPICK 소셜 로그인 보안 개선 결과

2026-12-02 · 로컬 소스, 격리 MySQL, 모의 공급자 응답 기준

## 1. 탈퇴 이후 외부 계정 연결 해제 · 부분 완료

기존에는 로컬 탈퇴 직후 공급자에게 한 번만 요청했다. 타임아웃이나 프로세스 중단 후 재처리할 기록이 남지 않았다.

회원 삭제와 재시도 등록을 같은 트랜잭션에서 처리한다. 기존 회원과 인증 토큰 삭제 경로를 사용해 외부 응답과 무관하게 앱 접근 권한을 폐기한다. 작업자는 DB에서 한 번에 하나의 실행권을 획득하며 45초 임대가 끝나면 중단된 작업을 다시 가져갈 수 있다. 최대 5회 시도하고 30·60·120·240초 간격으로 재시도한다. 토큰 만료 또는 최대 1시간 중 먼저 도래하는 시점까지만 암호화된 처리 정보를 보관한다. 성공하면 작업 행을 삭제하고, 최종 실패하면 암호문을 지우고 관리자 대시보드에 실패 건수를 표시한다.

Google과 Naver는 각 폐기 API의 응답을 확인한다. Kakao는 성공 응답의 사용자 ID가 탈퇴 대상과 일치해야 한다. Naver OIDC는 `/oauth2/revoke`를 사용한다. 격리 DB에서 공급자 장애, 실행권과 백오프, 작업자 재생성 후 재시도, 최종 실패 및 만료 시 암호문 삭제를 검증했다. 실제 공급자 연동 해제와 서비스 프로세스 전체 재시작은 운영 확인이 남아 있다. [Google 토큰 폐기](https://developers.google.com/identity/protocols/oauth2/web-server) · [Kakao 연결 끊기](https://developers.kakao.com/docs/latest/en/kakaologin/rest-api#unlink) · [Naver 토큰 폐기](https://developers.naver.com/docs/login/devguide/devguide.md)

변경 위치는 `SocialUnlinkJobs.java`, `ProviderRevocation.java`, `SocialMemberService.java`, `SocialLogin.java`, V60, `AdminPlaceService.java`, `AdminDashboard.tsx`, `adminApi.ts`, `compose.deploy.yaml`이다.

## 2. Google 탈퇴 승인 · 부분 완료

기존에는 계정 선택 후 반환된 공급자 ID를 확인했지만 로그인 시각은 검증하지 않았다. 이제 Google ID 토큰에 `auth_time`을 요청하고 Spring Security 검증을 통과한 토큰에서 5분 이내의 실제 인증 시각을 확인한다. 인증 시각이 없거나 만료됐거나 미래인 경우 승인을 발급하지 않는다. 승인은 현재 앱 회원 ID와 인증 버전 및 공급자 식별자에 묶여 2분 동안 단 한 번 사용할 수 있다. 승인 사용 직전에 앱 인증과 회원을 다시 확인한다.

모의 토큰과 회원으로 유효한 인증 시각, 만료 및 누락, 다른 앱 계정의 승인 사용, 승인 재사용 차단을 검증했다. 사용자 요청에 따라 실제 Google 본인확인과 별도 대체 수단 추가는 보류했다. Google 콘솔의 요구 설정과 배포 시 실제 클레임 반환을 확인해야 한다. [Google OIDC 매개변수와 클레임](https://developers.google.com/identity/openid-connect/reference)

변경 위치는 `SocialLogin.java`, `MypageAccount.tsx`, `SocialOAuthSecurityTests.java`, `SocialOidcValidationTests.java`다.

## 3. 여러 탭의 OAuth 인증 상태 · 로컬 구현 완료

이전에는 한 세션에 마지막 인증 요청과 복귀 경로만 남아 탭을 추가로 열면 기존 요청을 덮어썼다. 이제 세션마다 최대 8개 요청을 state별로 저장하며 5분 후 만료한다. 각 요청은 지정된 공급자의 콜백에서 한 번만 소비하고, 자신의 복귀 경로를 사용한다. 로그인 인증 세션은 계속 기존 JWT 쿠키에서 관리한다.

두 탭의 역순 콜백, 동일 state의 동시 소비 및 재사용 차단, 잘못된 state, 만료 및 최대 보관 개수를 로컬에서 확인했다. Google과 Naver의 검증기는 테스트용 서명 키로 issuer, audience, nonce, 서명과 만료 거부를 확인했다. 실제 공급자 브라우저의 다중 탭 검증은 운영 확인에 포함한다.

변경 위치는 `PendingOAuthRequests.java`, `SocialLogin.java`, `SecurityConfig.java`, `SocialLoginTests.java`, `SocialOAuthSecurityTests.java`, `SocialOidcValidationTests.java`다.

## 검증

- 격리 MySQL에서 Gradle 전체 테스트 및 빌드 통과. 50개 스위트에서 274개 통과, 실패·오류·건너뜀 0개.
- 프런트엔드 전체 테스트 238개 통과. TypeScript 검사와 프로덕션 정적 빌드 통과. ESLint 오류 0개, 경고 11개.
- 격리 Nginx 테스트에서 HTTPS 전환, 보안 헤더, 비공개 장소의 HTML·Next 데이터 접근 차단을 확인했다. 세 OAuth 콜백의 프록시와 접근 로그에서 모의 코드와 state가 빠지는 점을 확인했다. 백업 스크립트 테스트에서 권한, 보존 기간, 실패 시 임시 파일 정리를 확인했다. npm 감사에서 권고 0건을 확인했다.
- 이전 프런트 실패 중 하나는 관리자 검수 폼 테스트의 5초 제한 초과였고 다른 하나는 북마크 테스트의 비회원 인증 응답이 실제 흐름과 다른 상태였다. 테스트 동시 실행을 4개로 제한하고 북마크 테스트의 세션 모의를 바로잡았다. 전체 재실행에서 두 테스트가 모두 통과했다.
- 기존 보안 개선 13건 중 실제 SMTP 수신, 운영 백업과 외부 캐시, 실제 운영 브라우저 환경은 로컬 검사로 확인할 수 없다.

## 운영 확인

- V60 적용 후 Google·Kakao·Naver의 테스트 회원으로 로그인, 재로그인, 탈퇴와 공급자 계정의 연결 상태를 확인한다.
- `SOCIAL_UNLINK_KEY_BASE64`에 별도로 관리하는 32바이트 키를 설정하고 모든 인스턴스에서 같은 값을 쓴다. 미설정 시 공급자별 비밀값에서 키를 파생한다. 대기 작업 처리 후 키를 교체한다. 오랫동안 중단된 서비스의 만료 작업은 재기동 후 정리되며 기존 백업은 각각의 보존 정책을 따른다.
- 장애 및 재기동 뒤 작업 재개와 관리자 실패 표시를 확인한다. 실패 시 운영 담당자가 처리 결과를 검토한다. 대시보드 표시는 외부 경보 도구와 연결되어 있지 않다.
- 공급자 콘솔 등록 URI와 프로덕션 Nginx 콜백 및 Secure 쿠키를 확인한다.
