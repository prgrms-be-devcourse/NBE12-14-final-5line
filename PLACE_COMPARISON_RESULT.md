# 장소 비교 로컬 검증 결과

탐색 목록과 상세 화면에서 같은 종목의 장소를 최대 세 곳까지 선택한다. 선택은 현재 탭에서 유지된다. 두 곳 이상 선택하면 공유 가능한 비교 주소로 이동한다. 방문일에 따른 검증 요금, 차이만 보기, 위치 권한 기반 직선거리, 상세 및 길찾기를 제공한다.

## 화면
하단 바는 Lucian #178 Bulk selection dock을 적용했다. 모바일은 장소명과 작업 버튼을 두 줄에 배치하고, 비교 화면에서는 하단 바를 숨긴다. 레일바이크 운행 정보는 기존 상세 시간표 파서를 재사용해 요일별 운영시간 및 출발 회차를 나눴다.

[모바일](docs/place-comparison/bar-375.png) · [태블릿](docs/place-comparison/bar-768.png) · [데스크톱](docs/place-comparison/bar-1440.png) · [실제 비교 화면](docs/place-comparison/railbike-desktop.png)

## 변경 위치
- frontend/src/domains/place/comparison/ — 선택 상태, 선택 바, 조건 및 비교표
- frontend/src/app/(service)/compare/page.tsx — 비교 경로
- frontend/src/app/(service)/layout.tsx, _components/PlaceExplorer/PlaceExplorer.tsx, places/detail/_components/PlaceDetail/PlaceDetail.tsx — 비교 진입
- frontend/next.config.ts, frontend/src/app/_providers/QueryProvider.tsx — 탐색 컨트롤 위에 겹치던 개발 도구 표시 설정

## 검증
로컬 공개 장소 160·161로 비교 화면 이동과 평일·주말 운행 행 생성을 확인했다. 375·768·1440px에서 두 장소의 칩 겹침과 페이지 가로 넘침이 없었고 비교 버튼이 화면 안에 있었다. 프런트엔드 238개 테스트 및 정적 빌드 통과. 백엔드 회귀 테스트 Gradle 성공.

## 검증 범위
375×812px 브라우저에서 가평·김유정·경강 레일바이크를 상세 화면의 비교 버튼으로 선택했다. 세 선택 항목이 겹치지 않았고 페이지 너비가 넘치지 않았다. 비교표 안에서만 가로 스크롤이 발생했으며 비교 항목 열은 고정됐다. Lucian #008을 적용한 공유 버튼에서 복사 성공 및 기본 상태 복귀를 확인했다. [세 곳 선택](docs/place-comparison/bar-375-three.png) · [세 곳 비교 및 복사](docs/place-comparison/compare-375-three.png)

375px에서 세 장소의 이름과 카카오맵 버튼 사이에 최소 12px 간격이 있었다. 위치 조회 결과는 거리 버튼 옆에 표시되며 권한 거부와 조회 실패 안내가 구분된다.

모든 종목의 실제 요금 매칭과 방문 조건별 최저가 정확성은 추가 확인 대상이다. 구조를 인식하지 못한 운영시간은 원문을 보존한다.
