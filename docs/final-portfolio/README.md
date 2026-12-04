# OUTPICK · 액티비티 장소 탐색과 비교

지역과 활동을 고른 뒤 지도에서 장소를 찾고, 같은 종목의 운영시간·요금·이용 조건을 비교하는 서비스다. 여행자에게 중요한 것은 가장 낮은 숫자보다 **방문할 날, 같은 이용 조건에서 실제로 적용되는 가격**이다. 예를 들어 같은 레일바이크라도 2인승과 4인승의 차량당 금액은 서로 다른 상품이다.

이 문서는 루트 README에 반영할 수 있는 제안본이자 Notion 문서의 시작점이다. 2026-12-03 기준 `develop@7d7c809`와 해당 커밋 위의 로컬 출시 후보를 대상으로 한다. 후보에만 있는 변경은 아래 문서에서 따로 표시했다.

## 이용 흐름

1. **탐색** — 지역·시즌·실내외·종목으로 후보를 좁힌다. 목록과 카카오맵에서 같은 장소를 찾고 상세 페이지로 이동한다.
2. **방문 결정** — 스키는 리프트 시간권과 슬로프, 레일바이크는 차량과 출발 회차, 해수욕장은 개장 기간을 중심으로 본다. 실제 데이터가 있는 항목을 표시한다. 해변 접근 가능 여부와 입수 가능 여부는 별개다.
3. **비교와 저장** — 비회원도 같은 세부 종목 2~3곳을 비교하고 링크를 공유할 수 있다. 회원은 즐겨찾기와 관심 종목을 관리한다.
4. **정보 갱신** — 이용자는 오류를 제보하고 운영자는 근거와 적용 기간을 확인해 승인한다. 항목별 검수와 장소 자체의 공개 여부를 구별한다.

## 기술 구성과 로컬 시작

Next.js·React·TypeScript 정적 프런트엔드, Java 25·Spring Boot·Spring Security, MySQL 8.4·Flyway를 사용한다. Nginx가 정적 페이지, REST, 실시간 연결을 라우팅한다. 로컬 준비에는 JDK 25, `frontend/.nvmrc`에 맞는 Node, Docker Compose가 필요하다.

- 저장소 루트의 `.env.example`을 기준으로 개인 환경을 구성한 뒤 `make compose-up`으로 개발 DB를 시작한다. 설정값은 개인 환경에 둔다.
- `backend`에서 `./gradlew bootRun`, `frontend`에서 `npm ci`와 `npm run dev`를 실행한다. 기본 주소는 프런트 `localhost:3000`, 백엔드 `localhost:8080`이다. 지도와 소셜 로그인은 각 공급자 등록 설정이 필요하다.
- 백엔드 회귀는 `backend/gradlew`로 `build`를 실행한다. 프런트 검사 순서와 오프라인 API fixture 사용법은 `.github/workflows/frontend-ci.yml`이 기준이다. 출시용 정적 빌드에는 색인 가능한 공개 장소를 제공하는 API가 필요하다.
- 데모 프로필의 가상 장소, 공통 마이그레이션 데이터, 성능 측정용 합성 데이터는 용도가 다르다. 합성 부하는 격리 DB에서만 실행한다.

## 문서 찾아보기

- [시스템 아키텍처](SYSTEM_ARCHITECTURE.md) — 요청 경로, 인증, 지도, 검수, 실시간 집계, 배포
- [데이터베이스 ERD](DATABASE_ERD.md) — V64 실물 스키마, 테이블·뷰, 관계
- [기술적 의사결정](TECHNICAL_DECISIONS.md) — 선택지와 비용, 선택을 다시 검토할 조건
- [트러블슈팅](TROUBLESHOOTING.md) — 증상, 원인, 수정, 검증
- [프로젝트 성과](PROJECT_ACHIEVEMENTS.md) — 실측 조건, 전후 수치, 출시 검증 범위
- [개인 기여도](PERSONAL_CONTRIBUTION.md) — 작성자 커밋, 협업 경계, 이력서 문장
- [면접 준비](INTERVIEW_PREPARATION.md) — 질문, 답변, 직접 설명할 코드

## 검증 기준

로컬 출시 후보에서 백엔드 294개, 프런트엔드 249개 테스트와 양쪽 빌드가 통과했다. 격리 DB의 장소 692행 중 정적 색인 대상 553개에 대해 공개 API·사이트맵·생성 HTML의 ID가 일치했다. 숫자는 이 후보의 관측값이다. 배포 후 접속자 수나 가용률을 뜻하지 않는다.

버전별 근거는 저장소 루트의 `FINAL_RELEASE_RESULT.md`, `BACKEND_PERFORMANCE_RESULT.md`, `SOCIAL_LOGIN_SECURITY_RESULT.md`와 `WEBSOCKET_LOAD_TEST_RESULT.md`에서 확인할 수 있다. Notion에서는 Markdown 가져오기로 이 폴더를 가져온다. Mermaid가 일반 코드로 보이면 해당 코드 블록의 언어를 Mermaid로 선택한다. [프로젝트 저장소](https://github.com/prgrms-be-devcourse/NBE12-14-final-5line)
