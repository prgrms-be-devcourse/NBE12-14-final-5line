# OUTPICK 소셜 로그인 구현 결과

## 구현

- Spring Security OAuth2 Client로 Google과 카카오 로그인 및 최초 가입을 연결했다. Google의 OIDC 토큰과 `sub`, 카카오의 회원 식별자를 사용한다. 두 흐름의 OAuth state와 S256 PKCE를 검증한다.
- 회원은 제공자와 회원 식별자의 조합으로 식별한다. V58의 고유 제약으로 동시 최초 가입에서 같은 회원을 재사용한다. 소셜 계정에는 이메일과 비밀번호를 만들지 않으며 일반 회원 권한을 부여한다.
- 성공 시 OUTPICK의 기존 JWT·리프레시 쿠키를 발급하고 탐색이나 상세 페이지로 이동한다. 실패와 취소는 로그인 화면에 표시한다. 로그인·회원가입은 설정된 공급자 버튼을 표시한다. [Google 버튼 가이드](https://developers.google.com/identity/branding-guidelines) · [카카오 버튼 가이드](https://developers.kakao.com/docs/ko/kakaologin/design-guide)
- 마이페이지에서 연결된 계정으로 다시 인증한 뒤 탈퇴를 확정한다. 확정 요청에는 CSRF, 현재 OUTPICK 인증, 원래 회원의 인증 버전, 동일 소셜 계정이 모두 필요하다. 마지막 로그인 수단인 소셜 연결은 탈퇴에 포함해 해제한다. 외부 제공자의 해제 요청이 실패하면 계정 설정에서 연결 해제 상태를 확인하도록 안내한다. Google 재확인은 계정 선택을 사용하며, Google이 비밀번호를 다시 묻는지는 제공자 세션에 따라 달라진다.
- 개인정보처리방침에 소셜 가입 시 처리하는 제공자·식별자·표시 이름과 탈퇴 시 처리 방식을 반영했다.

## 환경설정

IntelliJ 백엔드 실행 구성에 `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET`, `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET`을 백엔드 환경변수로 전달한다. Docker Compose 운영 구성은 루트 `.env` 또는 배포 환경의 같은 이름을 전달한다. ID와 Secret이 모두 있어야 해당 버튼이 표시된다.

| 제공자 | 로컬 | 운영 |
| --- | --- | --- |
| Google | `http://localhost:8080/login/oauth2/code/google` | `https://outpick.chocobe.shop/login/oauth2/code/google` |
| 카카오 | `http://localhost:8080/login/oauth2/code/kakao` | `https://outpick.chocobe.shop/login/oauth2/code/kakao` |
| 네이버 | `http://localhost:8080/login/oauth2/code/naver` | `https://outpick.chocobe.shop/login/oauth2/code/naver` |

프런트는 `http://localhost:3000`에서 연다. 운영 콜백은 Nginx에서 세 공급자의 정확한 경로를 백엔드로 전달한다. Google의 로컬 웹 클라이언트 설정을 OUTPICK 콘솔에 등록된 것으로 교체했고, 두 공급자의 기존 등록 콜백과 코드가 일치한다. [Google 웹  OAuth 가이드](https://developers.google.com/identity/protocols/oauth2/web-server) · [카카오 REST API 가이드](https://developers.kakao.com/docs/ko/kakaologin/rest-api)

## 수정 파일

- 백엔드 `domain/member`의 `SocialLogin`, `SocialLoginController`, `SocialMemberService`와 기존 회원·인증 관련 파일, `SecurityConfig.java`
- `backend/build.gradle.kts`, `application.yaml`, `application-prod.yaml`, V58 마이그레이션, 인증·마이그레이션 테스트
- 프런트엔드 `SocialSignIn.tsx`, `AuthScreens.tsx`, `auth-forms.css`, `memberApi.ts`, 마이페이지, 개인정보처리방침, 공식 버튼 이미지
- `.env.example`, `compose.deploy.yaml`, `nginx/https.conf`

## 로컬 검증

- 스테이징 로컬 DB를 권한이 제한된 파일에 백업한 뒤 V51에서 V58까지 Flyway에 반영했다. 새 백엔드는 8080에서 실행 중이다.
- 375px 및 데스크톱 로그인·회원가입에서 두 버튼과 상세 페이지 복귀 URL을 확인했다. [모바일 로그인](docs/social-login/login-375.png)
- 실제 Google 계정 선택 화면과 카카오 로그인 진입을 확인했다. 로컬 HTTP 검증에서 두 공급자의 등록 콜백 주소, S256 PKCE, 임시 세션 쿠키 및 취소 처리를 확인했다.
- 프런트엔드 테스트 238건, 프로덕션 빌드와 백엔드 실행 파일 빌드가 통과했다. 백엔드 전체 265건의 첫 실행에서 실패한 3건은 state 인코딩과 Flyway 버전 단언을 수정했다. 최종 인증·마이그레이션 회귀 테스트 26건이 모두 통과했다.

## 네이버 추가 연동

- 기존 OUTPICK 네이버 웹 앱의 등록 콜백과 발급 설정을 로컬에서 사용한다. OIDC의 `sub`를 계정 식별에 쓰고, 콘솔에서 선택된 별명은 OUTPICK의 닉네임으로 사용한다. 별명이 전달되지 않으면 기본 닉네임을 쓴다. [네이버 개발 가이드](https://developers.naver.com/docs/login/devguide/devguide.md)
- V59를 적용해 네이버를 회원 로그인 방식에 추가했다. 기존 회원의 제공자, 식별자와 회원 ID를 보존한다. 탈퇴 재인증에 `auth_type=reauthenticate`를 쓰고 토큰 폐기 API로 연결 해제를 요청한다.
- 375px에서 로그인·회원가입의 공식 네이버 버튼과 원래 상세 페이지 복귀 주소를 확인했다. 실제 네이버 로그인 페이지 진입과 로컬에서 세 공급자의 취소 후 복귀를 확인했다. 프런트 테스트 238건과 백엔드 소셜 로그인·마이그레이션 테스트 6건이 통과했다. [네이버 버튼 가이드](https://developers.naver.com/docs/login/bi/bi.md)
- 네이버 개발자센터 상태는 ‘개발 중’이다. 등록된 관리자·테스터 계정으로 연결을 검증할 수 있으며, 일반 사용자 공개는 사전 검수 승인이 필요하다. [네이버 사전 검수 가이드](https://developers.naver.com/docs/login/verify/verify.md)

## 남은 확인

실제 계정이 제공자 화면에서 동의한 뒤 OUTPICK에 로그인하고, 탈퇴 시 제공자 연결까지 해제되는 흐름은 해당 계정으로 확인이 필요하다. 운영 도메인의 실제 OAuth 동작도 검증 전이다.
