# OUTPICK 최종 프런트엔드 디자인 개선 결과

2026-12-02 · 로컬 OUTPICK · Chrome · CSS 픽셀 기준

## 화면 변화

- 홈에서 검색과 종목을 고른 뒤 개인 추천을 바로 확인할 수 있다. 기존 추천 순서의 첫 3곳을 먼저 보여주고 요청하면 전체 목록을 펼친다. 계절 콘텐츠는 그 아래 작은 가로형 목록에 둔다.
- 탐색 도구에서 목록과 지도를 전환한다. 데스크톱 첫 방문에는 두 영역을 함께 보여준다. 사용자가 선택한 보기는 창 크기를 바꿔도 유지된다. 핀을 선택하면 상세 정보가 한 곳에 표시된다.
- 상세 페이지에서 대표 이미지와 장소명 다음에 방문 정보가 나온다. 긴 소개는 펼쳐 읽을 수 있다. 표의 숫자 폭과 셀 간격을 통일하고 가격은 오른쪽에 정렬했다. 장소 사진을 불러오지 못하면 종목 예시 이미지를 구분해 표시한다.
- 홈의 큰 사진과 계절 카드 아래에 반복되던 출처 문구를 푸터의 **이미지 출처**로 옮겼다. 개인정보처리방침 왼쪽에서 들어갈 수 있다. 상세 푸터에서는 해당 장소의 출처로 바로 이동한다. 확대 사진에서는 원본과 이용 조건을 바로 볼 수 있다.
- 카드의 카카오맵 길찾기는 북마크와 같은 흰색 원 안에 파란 핀을 표시한다. 마우스가 카드 본문을 지나면 툴팁은 숨겨지고, 아이콘에 직접 올리거나 키보드로 포커스하면 버튼 아래 사진 안에 나타난다.

## 동일 해상도의 전후 측정

375px은 높이 812px, 나머지는 높이 900px이다. 문서 시작점에서 첫 실제 추천 카드와 첫 검색 결과 카드 상단까지의 거리를 측정했다. 렌더링 속도 지표와는 구분된다.

| 너비 | 홈 전체 높이 | 첫 추천 카드 Y | 첫 검색 결과 Y |
|---:|---:|---:|---:|
| 375 | 5,868 → 2,438 | 2,329 → 742 | 471 → 376 |
| 768 | 3,609 → 1,903 | 1,517 → 702 | 373 → 290 |
| 984 | 3,963 → 2,045 | 1,466 → 682 | 373 → 290 |
| 1024 | 기준 누락 → 1,542 | 측정 불가 → 732 | 366 → 286 |
| 1440 | 기준 누락 → 1,594 | 측정 불가 → 740 | 382 → 294 |

1024px 및 1440px 개선 전 홈은 추천 응답이 도착하기 전에 캡처되어 추천 위치와 최종 높이의 전후 차이를 계산할 수 없었다.

### 상세 첫 방문 정보 표 상단 Y

| 종목 | 375px | 768px | 984px | 1024px | 1440px |
|---|---:|---:|---:|---:|---:|
| 스키 | 1,712 → 829 | 1,442 → 678 | 1,405 → 698 | 1,417 → 698 | 1,495 → 706 |
| 워터파크 | 1,706 → 775 | 1,432 → 678 | 1,371 → 698 | 1,383 → 698 | 1,461 → 706 |
| 루지 | 1,625 → 750 | 1,368 → 657 | 1,331 → 677 | 1,343 → 677 | 1,421 → 685 |
| 레일바이크 | 1,619 → 750 | 1,403 → 657 | 1,341 → 677 | 1,353 → 677 | 1,431 → 685 |
| 아이스스케이팅 | 표 없음 | 표 없음 | 표 없음 | 표 없음 | 표 없음 |
| 눈썰매 | 1,654 → 775 | 1,442 → 678 | 1,405 → 698 | 1,417 → 698 | 1,495 → 706 |
| 해수욕장 | 1,578 → 729 | 1,362 → 632 | 1,325 → 652 | 1,337 → 652 | 1,415 → 660 |

### 모바일 운영시간과 요금의 실제 위치

| 장소 | 비교한 항목 | 제목 Y 전 → 후 |
|---|---|---:|
| 곤지암리조트 스키장 | 스키장 운영 안내 | 3,291 → 752 |
| 곤지암리조트 스키장 | 확인된 정상 이용요금 | 1,583 → 1,022 |
| 강화루지(강화씨사이드리조트) | 탑승 횟수별 요금 | 2,632 → 1,636 |
| 가평 레일바이크 | 이용시간표 | 1,571 → 702 |
| 가평 레일바이크 | 차량·탑승 인원별 요금 | 2,164 → 1,168 |
| 강동 워터파크 | 워터파크 운영 안내 | 1,629 → 698 |
| 경주월드 스노우파크 | 눈썰매장 운영 안내 | 2,090 → 698 |
| 가계해수욕장 | 운영 정보 | 1,501 → 652 |

## 종목별 표시와 검증

- **스키** · 곤지암리조트에서 운영 안내, 정상 이용요금, 장비 대여, 방문일별 요금과 슬로프 진입을 확인했다. 모바일 슬로프 안내도의 원본 폭은 2,000px이었다. 해당 이미지 요청만 차단해 실패 안내와 공식 안내 링크가 나타나는 것도 확인했다.
- **워터파크** · 운영 안내를 먼저 표시하고 입장권과 주차비를 구별한다. 장비 대여는 제외한다. 표본 136번에는 금액을 대체할 공식 안내가 있다. 개별 어트랙션 정보와 공식 안내 링크는 기존 데이터의 유무에 따라 제공한다.
- **루지** · 탑승 횟수별 요금과 동반 조건을 구분한다. **레일바이크**는 평일·주말 회차표 다음에 차량당 요금을 표시한다. 실제 표본에서 2인승 36,000원과 4인승 48,000원이 서로 다른 행에 표시됐다.
- **아이스스케이팅** · 일반 운영시간과 자유 스케이팅·정빙을 구분한다. 강릉 아이스아레나에서는 등록된 요금표가 없어 빈 가격 영역을 생략했다.
- **눈썰매** · 시즌 운영과 입장을 중심으로 구성하고 동일 적용 조건은 모아 표시한다. 종합시설 이용권에 썰매 포함이 명시됐을 때만 해당 조건을 표시한다.
- **해수욕장** · 개장 기간·이용시간·편의시설을 우선 배치하고 요금 영역을 생략한다. 해변 접근 시간과 입수 허용 여부는 별도로 취급한다.

## 실제 상호작용과 회귀 검증

- 5개 너비에서 홈·탐색·종목 상세 7개·슬로프를 열었다. 문서 가로 넘침이 발견된 화면은 0개였다.
- 984px에서 선택한 지도 보기를 1024·1440·768·375px로 변경해도 유지했다. 같은 마커를 선택하고 닫았을 때 화면 좌표는 (451, 635)로 같았고 선택 패널 개수는 0 → 1 → 0이었다. 모바일에서 목록 → 지도 → 목록 전환 후 스크롤은 360px로 복귀했다.
- 추천 3 → 9 → 3곳 전환을 확인했다. 푸터 링크 순서, 전체 사진 출처 337곳, 곤지암 사진의 작가·원본·CC BY 3.0 링크를 실제 화면에서 확인했다.
- 길찾기와 북마크는 같은 크기의 흰 원형 버튼이다. 카드 본문에 마우스를 올리면 안내가 숨고, 파란 핀에 직접 올리면 안내가 사진 안쪽에 표시됐다.
- Node 26.13.0 · 프런트엔드 전체 테스트 46개 파일 238건 통과 · Next.js 프로덕션 빌드 성공.

## 스크린샷

[개선 전](docs/design-review/final-2026-12-02/before/) · [개선 후](docs/design-review/final-2026-12-02/after/)

[모바일 홈 전](docs/design-review/final-2026-12-02/before/375-home.jpg) · [후](docs/design-review/final-2026-12-02/after/375-home.jpg) · [스키 요금표](docs/design-review/final-2026-12-02/after/375-ski-price.jpg) · [선택한 지도 마커](docs/design-review/final-2026-12-02/after/984-map-selected.jpg) · [길찾기 호버](docs/design-review/final-2026-12-02/after/984-directions-hover.jpg) · [이미지 출처](docs/design-review/final-2026-12-02/after/984-photo-credits.jpg)

## 수정 파일

다음은 이번 디자인 반영 파일이다. 경로는 프로젝트 루트 기준이다.

- `frontend/src/app/(service)/_components/HomePage.tsx`
- `frontend/src/app/(service)/_components/PhotoFooterLinks.tsx`
- `frontend/src/app/(service)/_components/PlaceExplorer/PlaceExplorer.tsx`
- `frontend/src/app/(service)/_components/PlaceExplorer/PlaceExplorer.css`
- `frontend/src/app/(service)/_components/PlaceExplorer/PlaceExplorer.test.tsx`
- `frontend/src/app/(service)/_components/PlaceExplorer/KakaoDirectionsButton.tsx`
- `frontend/src/app/(service)/photo-credits/page.tsx`
- `frontend/src/app/(service)/photo-credits/PhotoCredits.tsx`
- `frontend/src/domains/recommendation/HomeRecommendations.tsx`
- `frontend/src/domains/place/components/PlaceArtwork/PlaceArtwork.tsx`
- `frontend/src/domains/place/components/PlaceCardBody.tsx`
- `frontend/src/domains/place/components/PlacePhoto/PlacePhoto.test.tsx`
- `frontend/src/app/(service)/places/slopes/SkiSlopes.tsx`
- `frontend/src/app/(service)/places/detail/_components/PlaceDetail/PlaceDetail.tsx`
- `frontend/src/app/(service)/places/detail/_components/PlaceDetail/VisitLayout.css`
- `frontend/src/app/(service)/places/detail/_components/PlaceMedia.tsx`
- `frontend/src/app/(service)/places/detail/_components/ResearchEvidencePanel.tsx`
- `frontend/src/app/(service)/places/detail/_components/CategoryPlaceDetails.tsx`
- `frontend/src/app/(service)/places/detail/_components/CategoryPlaceDetails.test.tsx`
- `frontend/src/app/(service)/places/detail/_components/VisitDatePrices.tsx`
- `frontend/src/app/(service)/places/detail/_components/PlaceVerifiedPricePanel/PlaceVerifiedPricePanel.tsx`
- `frontend/src/app/(service)/places/detail/_components/PlaceActivityDetailsPanel/PlaceActivityDetailsPanel.tsx`

## 검증 범위와 남은 점

로컬 DB의 종목별 실제 대표 장소를 사용했다. 전체 시설의 가격과 운영 일정의 최신성, 운영 서버 배포 상태는 이번 디자인 검증에 포함되지 않는다. 등록된 사진의 권리자·원본·이용 조건은 원자료를 사용했다. 원본 이미지 자체의 워터마크를 유지한다. 외부 지도와 이미지 전송의 네트워크 지연은 환경에 따라 달라진다.
