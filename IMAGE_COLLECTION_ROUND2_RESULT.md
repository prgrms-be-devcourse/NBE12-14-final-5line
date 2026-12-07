# OUTPICK 실제 대표 사진 2차 수집 결과

확인일 2026-12-03 · 로컬 공개 장소 553곳 · 집계 단위 Place ID

**실제 사진 394 → 455곳(71.2% → 82.3%).** 1차 미확보 159곳 가운데 61곳을 반영했다. 98곳은 기존 카테고리 예시 이미지를 유지한다. 차이는 반올림 전 기준 11.0%p다. 1차 수집 기록은 [기존 보고서](IMAGE_COLLECTION_RESULT.md)에 보존했다.

## 카테고리별 결과

| 종목 | 1차 미확보 | 신규 반영 | 잔여 |
|---|---:|---:|---:|
| 스키 | 1 | 1 | 0 |
| 워터파크 | 27 | 9 | 18 |
| 눈썰매 | 26 | 2 | 24 |
| 아이스스케이팅 | 39 | 17 | 22 |
| 루지 | 0 | 0 | 0 |
| 레일바이크 | 1 | 0 | 1 |
| 해수욕장 | 65 | 32 | 33 |
| **합계** | **159** | **61** | **98** |

## 출처와 이용 조건

출처별로 관광공사 TourAPI 51곳, Wikimedia Commons 6곳, 공공누리 개별 저작물 3곳, 양산시 관광 홈페이지 1곳을 반영했다. 장소명과 지역·주소를 대조하고, 사진 제목과 사진에 보이는 시설을 확인했다. 공공누리 유형은 이미지별로 확인했다. 변경 금지 사진을 포함해 원본을 보존하고 화면에서는 비율을 유지한다. 출처 표기와 라이선스 링크는 기존 사진 컴포넌트와 사진 출처 페이지에서 사용한다.

라이선스별 반영 장소는 CC BY-SA 4.0 4곳, 공공누리 제1유형 26곳, 공공누리 제3유형 29곳, CC BY-SA 2.0 kr 2곳이다. 신규 JPEG 파일은 56개다. 동일 시설에 대응하는 기존 Place ID는 유지했고 같은 사진 파일은 재사용했다.

지자체 관광·보도·사진 자료실, 시설 관리기관과 공식 홍보물, 공공누리 개별 저작물, 포토코리아와 Commons까지 후보를 넓혔다. 포토코리아에서는 이번 반영분에 쓸 권리 근거를 추가 확보하지 못했다. 저작권 표기만 있는 시설 홈페이지, 종합 리조트의 다른 시설, 동명 해변 사진은 보류했다.

## 주요 시설과 곤지암 교체 검토

- 에덴밸리는 양산시 관광 페이지에서 스키장 전경과 어실로 1206 주소, 공공누리 제1유형 표기를 확인했다. [양산시](https://yangsan.go.kr/tour/contents.do?mid=0301010104)
- 오션월드·김해 롯데워터파크·하이원 워터월드는 해당 워터파크를 식별할 수 있는 관광공사 사진을 반영했다. 아래 목록에 사진별 원본 및 이용 조건을 기록했다. [오션월드](https://access.visitkorea.or.kr/ms/detail.do?cotId=006d4189-1cb1-48ed-97e1-a9c294a262f8) · [롯데워터파크](https://access.visitkorea.or.kr/ms/detail.do?cotId=65256f69-6bbe-43d4-b18f-9e3244084788)
- 에버랜드 스노우 버스터는 촬영자가 공개한 해당 시설의 **입구 사진**을 적용했다. [Commons 파일 설명](https://commons.wikimedia.org/wiki/File:Everland_snow_buster_%281%29.jpg)
- 곤지암리조트 스키장(175)은 기존 사진을 유지했다. 기존 파일에서 촬영일을 확인할 수 없고 관광공사 페이지의 2026-11-10은 수정일이다. 경기도가 2025-11-25 게시한 기사에 곤지암 스키장의 “작년 겨울” 전경과 사진가·공공누리 제1유형 표기가 있다. 촬영 시기를 좁힐 수 있지만 기존 사진보다 최근이라는 비교 근거가 없어 교체 후보로 남긴다. [기존 사진 출처](https://access.visitkorea.or.kr/acm/detail.do?cotId=df28d1f5-22e9-4917-9f45-d7f9a2268c9e) · [경기도 기사](https://gnews.gg.go.kr/news/news_view.do?N=&b_code=&c_code=C076&lastidx=10&number=202511242310088923C076&s_code=C501&scrollidx=&type_m=sub)

## 검증

- 백엔드 전체 회귀 테스트 294개 통과(실패·오류·건너뜀 0개).
- 프런트엔드 전체 테스트 48개 파일, 250개 테스트 통과. 로컬 공개 API를 사용한 프로덕션 빌드 성공. sitemap과 정적 HTML이 공개 장소 553곳과 일치했다.
- 실제 서비스의 대표 사진 선택 함수에 553곳을 입력했다. 기존 수집 기록 58건의 동일성을 확인했다. 신규 61건 각각에서 원본·로컬·빌드 파일이 바이트 단위로 같고 이미지 디코딩이 성공했다. 출처·라이선스·원본 링크와 출처 표시 문자열도 검사했다.
- 변경 자료는 [사진 목록](frontend/src/domains/place/lib/collectedPlacePhotos.json)과 [대표 사진 파일](frontend/public/place-photos/collected/)에 있다. 각 사진의 확인일은 2026-12-03이다.

## 반영한 사진 61곳

| ID | 카테고리 · 장소 | 대조한 주소 | 출처 표시 | 이용 조건 | 근거 |
|---:|---|---|---|---|---|
| 180 | 스키 · 에덴밸리리조트 스키장 | 경상남도 양산시 원동면 어실로 1206 | 양산시 · 에덴밸리 스키장 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://yangsan.go.kr/tour/contents.do?mid=0301010104) · [사진 원본](https://yangsan.go.kr/tour/img/sub/03/winter_02.jpg) |
| 541 | 워터파크 · 금호리조트 화순 아쿠아나 | 전남 화순군 북면 옥리길 14-21 | 한국관광공사 TourAPI · 화순_금호리조트 화순아쿠아나 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/32/3397832_image2_1.JPG) · 관광 콘텐츠 129185, 이미지 3397832_1 |
| 542 | 워터파크 · 김해 롯데워터파크 | None | 한국관광공사 TourAPI · 김해_김해 롯데워터파크 (8).jpg | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/36/4110436_image2_1.jpg) · 관광 콘텐츠 1921423, 이미지 4110436_1 |
| 547 | 워터파크 · 롯데리조트 부여 아쿠아가든 | 충청남도 부여군 규암면 백제문로 400 | 한국관광공사 TourAPI · 롯데리조트부여 아쿠아가든 (8) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/35/3036735_image2_1.jpg) · 관광 콘텐츠 3036763, 이미지 3036735_4 |
| 550 | 워터파크 · 비발디파크 오션월드 | None | 한국관광공사 TourAPI · 홍천_오션월드 (2).jpg | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/10/4078010_image2_1.jpg) · 관광 콘텐츠 129137, 이미지 4078010_4 |
| 553 | 워터파크 · 소노문 단양 오션플레이 | None | 한국관광공사 TourAPI · 단양_소노벨 단양 오션플레이 (1).jpg | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/90/4077990_image2_1.jpg) · 관광 콘텐츠 127953, 이미지 4077990_1 |
| 554 | 워터파크 · 신북온천 리조트 | None | 한국관광공사 TourAPI · 포천_신북온천리조트 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/05/3489205_image2_1.png) · 관광 콘텐츠 1601852, 이미지 3489205_3 |
| 559 | 워터파크 · 제주신화월드 신화워터파크 | None | 한국관광공사 TourAPI · 서귀포_신화워터파크 (3).jpg | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/53/4078553_image2_1.jpg) · 관광 콘텐츠 2562239, 이미지 4078553_1 |
| 563 | 워터파크 · 파라다이스시티 씨메르 | None | 한국관광공사 TourAPI · 인천_파라다이스 씨티 씨메르(인천) (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/14/3352414_image2_1.jpg) · 관광 콘텐츠 2650745, 이미지 3352414_1 |
| 566 | 워터파크 · 하이원 워터월드 | None | 한국관광공사 TourAPI · 정선_하이원워터월드 (2).JPG | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/39/4110739_image2_1.JPG) · 관광 콘텐츠 2774498, 이미지 4110739_1 |
| 503 | 눈썰매 · 뚝섬한강공원 눈썰매장 | None | 한국관광공사 TourAPI · 서울_광진_뚝섬눈썰매장43 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/05/1985305_image2_1.jpg) · 관광 콘텐츠 1148818, 이미지 1985305_1 |
| 512 | 눈썰매 · 에버랜드 스노우 버스터 | None | Whitetiger · Everland snow buster (1).jpg | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0) | [제공처](https://commons.wikimedia.org/wiki/File:Everland_snow_buster_%281%29.jpg) · [사진 원본](https://upload.wikimedia.org/wikipedia/commons/4/4c/Everland_snow_buster_%281%29.jpg) |
| 3 | 아이스스케이팅 · 강릉하키센터 | 강원특별자치도 강릉시 수리골길 98 (포남동) | Christophe95 · Gangneung Hockey Centre in 2018.jpg | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0) | [제공처](https://commons.wikimedia.org/wiki/File:Gangneung_Hockey_Centre_in_2018.jpg) · [사진 원본](https://upload.wikimedia.org/wikipedia/commons/2/29/Gangneung_Hockey_Centre_in_2018.jpg) |
| 7 | 아이스스케이팅 · 남구 빙상장 | 부산광역시 남구 백운포로 106 (용호동) | 한국관광공사 TourAPI · 부산 남구 실내빙상장 (6) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/85/3060285_image2_1.JPG) · 관광 콘텐츠 3060292, 이미지 3060285_5 |
| 13 | 아이스스케이팅 · 별내클린센터(별내아이스링크) | 경기도 남양주시 덕송3로 76 (별내동) | 한국관광공사 TourAPI · 남양주별내빙상장 (14) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/35/3013335_image2_1.jpg) · 관광 콘텐츠 3013742, 이미지 3013335_1 |
| 14 | 아이스스케이팅 · 북구문화빙상센터-부산실내빙상장 | 부산광역시 북구 금곡대로46번길 50 (덕천동) | 한국관광공사 TourAPI · 부산북구실내빙상장 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/12/3080312_image2_1.JPG) · 관광 콘텐츠 3080317, 이미지 3080312_1 |
| 15 | 아이스스케이팅 · 분당올림픽스포츠센터 빙상장 | 경기도 성남시 분당구 중앙공원로 35 (서현동) | 한국관광공사 TourAPI · 분당올림픽스포츠센터 아이스링크 (16) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/37/3062537_image2_1.jpg) · 관광 콘텐츠 131323, 이미지 3062537_1 |
| 19 | 아이스스케이팅 · 스피드스케이팅경기장 | 강원특별자치도 강릉시 수리골길 100 (포남동) | Christophe95 · Gangneung Oval 1.jpg | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0) | [제공처](https://commons.wikimedia.org/wiki/File:Gangneung_Oval_1.jpg) · [사진 원본](https://upload.wikimedia.org/wikipedia/commons/c/c0/Gangneung_Oval_1.jpg) |
| 21 | 아이스스케이팅 · 안양실내빙상장 | 경기도 안양시 동안구 평촌대로 389 (비산동) | 한국관광공사 TourAPI · 안양_안양도시공사 빙상장 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/65/3577765_image2_1.jpg) · 관광 콘텐츠 131978, 이미지 3577765_1 |
| 27 | 아이스스케이팅 · 춘천송암스포츠타운 빙상장 | 송암동 700-3 | 한국관광공사 TourAPI · 춘천송암레포츠타운빙상장16 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/72/3007672_image2_1.jpg) · 관광 콘텐츠 3007677, 이미지 3007672_3 |
| 28 | 아이스스케이팅 · 탄천종합운동장체육회관빙상장 | 야탑동 486번지 | 한국관광공사 TourAPI · 성남_탄천종합운동장 빙상장 (4) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/40/3490540_image2_1.jpeg) · 관광 콘텐츠 665164, 이미지 3490540_5 |
| 29 | 아이스스케이팅 · 태릉선수촌 국제스케이트장 | 서울특별시 노원구 화랑로 727 (공릉동) | 평창동스케이트삼촌 · 태릉 국제 스케이트장 2.jpg | [CC BY-SA 2.0 kr](https://creativecommons.org/licenses/by-sa/2.0/kr/deed.en) | [제공처](https://commons.wikimedia.org/wiki/File:%ED%83%9C%EB%A6%89_%EA%B5%AD%EC%A0%9C_%EC%8A%A4%EC%BC%80%EC%9D%B4%ED%8A%B8%EC%9E%A5_2.jpg) · [사진 원본](https://upload.wikimedia.org/wikipedia/commons/8/88/%ED%83%9C%EB%A6%89_%EA%B5%AD%EC%A0%9C_%EC%8A%A4%EC%BC%80%EC%9D%B4%ED%8A%B8%EC%9E%A5_2.jpg) |
| 375 | 아이스스케이팅 · 태릉국제스케이트장 | 서울특별시 노원구 화랑로 727 (공릉동) | 평창동스케이트삼촌 · 태릉 국제 스케이트장 2.jpg | [CC BY-SA 2.0 kr](https://creativecommons.org/licenses/by-sa/2.0/kr/deed.en) | [제공처](https://commons.wikimedia.org/wiki/File:%ED%83%9C%EB%A6%89_%EA%B5%AD%EC%A0%9C_%EC%8A%A4%EC%BC%80%EC%9D%B4%ED%8A%B8%EC%9E%A5_2.jpg) · [사진 원본](https://upload.wikimedia.org/wikipedia/commons/8/88/%ED%83%9C%EB%A6%89_%EA%B5%AD%EC%A0%9C_%EC%8A%A4%EC%BC%80%EC%9D%B4%ED%8A%B8%EC%9E%A5_2.jpg) |
| 528 | 아이스스케이팅 · 목동 실내빙상장 | None | Jpbarrass · Mokdong Ice Rink.jpg | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0) | [제공처](https://commons.wikimedia.org/wiki/File:Mokdong_Ice_Rink.jpg) · [사진 원본](https://upload.wikimedia.org/wikipedia/commons/3/39/Mokdong_Ice_Rink.jpg) |
| 529 | 아이스스케이팅 · 별내커뮤니티센터 빙상장 | 경기 남양주시 덕송3로 76 별내클린센터 2층 | 한국관광공사 TourAPI · 남양주별내빙상장 (14) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/35/3013335_image2_1.jpg) · 관광 콘텐츠 3013742, 이미지 3013335_1 |
| 530 | 아이스스케이팅 · 부산 남구빙상장 | None | 한국관광공사 TourAPI · 부산 남구 실내빙상장 (6) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/85/3060285_image2_1.JPG) · 관광 콘텐츠 3060292, 이미지 3060285_5 |
| 533 | 아이스스케이팅 · 송암스포츠타운 빙상장 | None | 한국관광공사 TourAPI · 춘천송암레포츠타운빙상장16 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/72/3007672_image2_1.jpg) · 관광 콘텐츠 3007677, 이미지 3007672_3 |
| 534 | 아이스스케이팅 · 신세계 센텀시티 아이스링크 | None | 한국관광공사 TourAPI · 센텀시티 아이스링크_6 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/51/1020251_image2_1.jpg) · 관광 콘텐츠 1019616, 이미지 1020251_1 |
| 538 | 아이스스케이팅 · 전주 화산체육관 빙상경기장 | None | 한국관광공사 TourAPI · 전주빙상경기장 (5) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/10/3066510_image2_1.jpg) · 관광 콘텐츠 3066521, 이미지 3066510_2 |
| 380 | 해수욕장 · 경포대해수욕장 | None | 한국관광공사 TourAPI · 강릉_경포해수욕장 (3).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/91/4145191_image2_1.jpg) · 관광 콘텐츠 128758, 이미지 4145191_1 |
| 392 | 해수욕장 · 주문진해변해수욕장 | None | 한국관광공사 TourAPI · 주문진해변_3 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/71/2921971_image2_1.jpg) · 관광 콘텐츠 125699, 이미지 2921971_1 |
| 399 | 해수욕장 · 교암리해수욕장 | None | 한국관광공사 TourAPI · 강원_고성_교암해변 (3).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/34/4165534_image2_1.jpg) · 관광 콘텐츠 125715, 이미지 4165534_1 |
| 403 | 해수욕장 · 명파리해수욕장 | None | 한국관광공사 TourAPI · 고성군_명파해변 (2).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/59/4120659_image2_1.jpg) · 관광 콘텐츠 126776, 이미지 4120659_1 |
| 406 | 해수욕장 · 반암리해수욕장 | None | 한국관광공사 TourAPI · 반암해변 (7) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/97/3070097_image2_1.jpg) · 관광 콘텐츠 126727, 이미지 3070097_5 |
| 408 | 해수욕장 · 봉포리해수욕장 | None | 한국관광공사 TourAPI · 고성_봉포해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/37/3516837_image2_1.jpg) · 관광 콘텐츠 125692, 이미지 3516837_1 |
| 410 | 해수욕장 · 삼포2리해수욕장 | None | 한국관광공사 · 삼포2리해변 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.kogl.or.kr/recommend/recommendDivView.do?recommendIdx=2395&division=img) · [사진 원본](https://www.kogl.or.kr/upload_recommend/thumb_V/%EC%A7%80%EC%97%AD%EB%B3%84%EA%B4%80%EA%B4%91%EC%A7%80/%EA%B0%95%EC%9B%90%EB%8F%84/%EA%B3%A0%EC%84%B1/thumb_%EC%82%BC%ED%8F%AC2%EB%A6%AC%ED%95%B4%EB%B3%80_001.jpg) |
| 412 | 해수욕장 · 아야진리해수욕장 | None | 한국관광공사 TourAPI · 강원_고성_아야진해변_1.jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/06/4109206_image2_1.jpg) · 관광 콘텐츠 125684, 이미지 4109206_1 |
| 414 | 해수욕장 · 천진리해수욕장 | None | 한국관광공사 TourAPI · 고성_천진해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/61/3517261_image2_1.jpg) · 관광 콘텐츠 125686, 이미지 3517261_1 |
| 415 | 해수욕장 · 청간리해수욕장 | None | 한국관광공사 TourAPI · 고성_청간해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/97/3516897_image2_1.jpg) · 관광 콘텐츠 126789, 이미지 3516897_1 |
| 416 | 해수욕장 · 초도리해수욕장 | None | 한국관광공사 TourAPI · 고성_초도해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/69/3589669_image2_1.jpg) · 관광 콘텐츠 126777, 이미지 3589669_1 |
| 431 | 해수욕장 · 장호해수욕장 | None | 한국관광공사 TourAPI · 장호해변_1 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/13/2921513_image2_1.jpg) · 관광 콘텐츠 125711, 이미지 2921513_5 |
| 442 | 해수욕장 · 농소해수욕장 | None | 한국관광공사 TourAPI · 거제_농소몽돌해변 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/91/3519191_image2_1.jpg) · 관광 콘텐츠 126580, 이미지 3519191_1 |
| 450 | 해수욕장 · 사량도 대항해수욕장 | None | 한국관광공사 TourAPI · 통영_대항해수욕장 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/08/3580408_image2_1.jpg) · 관광 콘텐츠 2723514, 이미지 3580408_1 |
| 451 | 해수욕장 · 관성해수욕장 | None | 한국관광공사 TourAPI · 경주_관성솔밭해변 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/69/3518969_image2_1.jpg) · 관광 콘텐츠 1621854, 이미지 3518969_1 |
| 452 | 해수욕장 · 나정해수욕장 | None | 한국관광공사 TourAPI · 나정고운모래해변 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/82/3538582_image2_1.jpg) · 관광 콘텐츠 128679, 이미지 3538582_image2_1.jpg |
| 454 | 해수욕장 · 오류해수욕장 | None | 한국관광공사 TourAPI · 오류고아라해변 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/47/3034247_image2_1.jpg) · 관광 콘텐츠 129161, 이미지 3034247_2 |
| 455 | 해수욕장 · 전촌해수욕장 | None | 한국관광공사 TourAPI · 경주_전촌솔밭해변 (3).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/51/4039651_image2_1.jpg) · 관광 콘텐츠 128680, 이미지 4039651_1 |
| 456 | 해수욕장 · 떼뿌루해수욕장 | None | 인천광역시 · 소야도 뗏부루해수욕장 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.kogl.or.kr/recommend/recommendDivView.do?recommendIdx=29415&division=img) · [사진 원본](https://www.kogl.or.kr/upload_recommend/thumb_V/%EC%A7%80%EC%97%AD%EB%B3%84%EA%B4%80%EA%B4%91%EC%A7%80/%EC%9D%B8%EC%B2%9C%EA%B4%91%EC%97%AD%EC%8B%9C/%EC%9D%B8%EC%B2%9C%ED%88%AC%EC%96%B4/t_1228.jpg) |
| 459 | 해수욕장 · 옹암해수욕장 | None | 한국관광공사 TourAPI · 옹진_장봉도 옹암해변 (7) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/62/3355862_image2_1.jpg) · 관광 콘텐츠 125497, 이미지 3355862_1 |
| 461 | 해수욕장 · 장골해수욕장 | None | 한국관광공사 TourAPI · 인천_옹진_자월도 장골해변 (6).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/43/4132543_image2_1.jpg) · 관광 콘텐츠 125499, 이미지 4132543_1 |
| 465 | 해수욕장 · 홀통해수욕장 | 전남 무안군 현경면 홀통길 198-1 | 한국관광공사 TourAPI · 무안_홀통유원지·홀통해변 (3) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/57/3516557_image2_1.jpg) · 관광 콘텐츠 127706, 이미지 3516557_1 |
| 466 | 해수욕장 · 율포솔밭해수욕장 | None | 한국관광공사 TourAPI · 전남_보성_율포해수욕장(솔밭해변) (6) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/27/3370527_image2_1.JPG) · 관광 콘텐츠 2022601, 이미지 3370527_1 |
| 474 | 해수욕장 · 만성리해수욕장 | None | 한국관광공사 TourAPI · 만성리 검은모래해변 (7) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/62/3306362_image2_1.jpg) · 관광 콘텐츠 127547, 이미지 3306362_2 |
| 476 | 해수욕장 · 웅천해수욕장 | None | 한국문화관광연구원 · 웅천친수공원해변 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.kogl.or.kr/recommend/recommendDivView.do?recommendIdx=3272&division=img) · [사진 원본](https://www.kogl.or.kr/upload_recommend/thumb_V/%EC%A7%80%EC%97%AD%EB%B3%84%EA%B4%80%EA%B4%91%EC%A7%80/%EC%A0%84%EB%9D%BC%EB%82%A8%EB%8F%84/%EC%97%AC%EC%88%98/thumb_%EC%9B%85%EC%B2%9C%EC%B0%AC%EC%88%98%EA%B3%B5%EC%9B%90%ED%95%B4%EB%B3%80_02.jpg) |
| 479 | 해수욕장 · 보길 예송해수욕장 | None | 한국관광공사 TourAPI · 완도_예송해수욕장 (1).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/63/4002063_image2_1.jpg) · 관광 콘텐츠 126309, 이미지 4002063_1 |
| 480 | 해수욕장 · 보길 중리해수욕장 | None | 한국관광공사 TourAPI · 중리해수욕장 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/67/3459667_image2_1.jpg) · 관광 콘텐츠 126304, 이미지 3459667_1 |
| 481 | 해수욕장 · 보길 통리해수욕장 | None | 한국관광공사 TourAPI · 완도_통리해수욕장 (2).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/78/4002178_image2_1.jpg) · 관광 콘텐츠 129547, 이미지 4002178_1 |
| 482 | 해수욕장 · 생일 금곡해수욕장 | None | 한국관광공사 TourAPI · 금곡해수욕장 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/10/2516110_image2_1.jpg) · 관광 콘텐츠 1916699, 이미지 2516110_image2_1.jpg |
| 485 | 해수욕장 · 청산 신흥해수욕장 | None | 한국관광공사 TourAPI · 완도_신흥해수욕장 (7) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/90/3591590_image2_1.jpg) · 관광 콘텐츠 129542, 이미지 3591590_6 |
| 492 | 해수욕장 · 이호해수욕장 | 제주특별자치도 제주시 도리로 20 | 한국관광공사 TourAPI · 제주_이호테우 해변 (8).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/39/4096639_image2_1.jpg) · 관광 콘텐츠 126448, 이미지 4096639_6 |
| 497 | 해수욕장 · 방주골(백리포)해수욕장 | None | 한국관광공사 TourAPI · 태안_백리포해수욕장 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [제공처](https://www.data.go.kr/data/15101578/openapi.do) · [사진 원본](https://tong.visitkorea.or.kr/cms/resource/87/3553187_image2_1.jpg) · 관광 콘텐츠 1626917, 이미지 3553187_1 |

## 예시 이미지 유지 98곳

아래 장소는 조사한 출처에서 해당 시설임을 확인할 수 있고 공개 서비스 재사용 조건까지 입증되는 사진을 확보하지 못했다. 이후 확인할 수 있도록 Place ID를 유지한다.

- 제주아쿠아나(540)는 확인한 관광공사 사진이 호텔 외관 위주여서 워터파크 대표 사진으로 보류했다.
- 구미 낙동강 스노우파크(500)는 확인된 지자체 사진이 여름 물놀이장을 담고 있었다. [구미시 자료](https://www.gumi.go.kr/portal/board/post/view.do?bcIdx=211&idx=841675&mid=0504020000)
- 이순신 빙상장 관련 아산시 보도 영상은 상업적 이용이 제한되는 제4유형이다. [아산시 자료](https://adwar.asan.go.kr/develop/m_news/?PageNo=534&cate=broadcast&m_mode=view&pds_no=2020081911120143181)
- 경강레일바이크(162)는 인근 역과 다른 출발 지점 사진을 배제했다.

| ID | 카테고리 | 장소 | 주소 |
|---:|---|---|---|
| 354 | 워터파크 | 휘닉스 블루캐니언 | 강원특별자치도 평창군 봉평면 태기로 174 |
| 355 | 워터파크 | 알펜시아 오션700 | 강원특별자치도 평창군 대관령면 솔봉로 325 |
| 362 | 워터파크 | 스플라스 리솜 | 충청남도 예산군 덕산면 온천단지3로 45-7 |
| 540 | 워터파크 | 금호리조트 제주 아쿠아나 | 제주 서귀포시 남원읍 태위로 522-12 |
| 543 | 워터파크 | 더위크앤 아쿠아벤처 | 주소 미기재 |
| 544 | 워터파크 | 디오션 워터파크 | 주소 미기재 |
| 545 | 워터파크 | 라이프스포츠 수원 워터파크 | 주소 미기재 |
| 546 | 워터파크 | 라테라스 리조트 워터파크 | 주소 미기재 |
| 548 | 워터파크 | 모나 용평 워터파크 | 주소 미기재 |
| 549 | 워터파크 | 배다골테마파크 워터파크 | 주소 미기재 |
| 551 | 워터파크 | 뽀로로 아쿠아빌리지 | 경주시 보문로 182-27 |
| 555 | 워터파크 | 아일랜드 캐슬 | 의정부시 장곡로 22 |
| 556 | 워터파크 | 아쿠와조이 | 주소 미기재 |
| 557 | 워터파크 | 울산대공원 아쿠아시스 | 주소 미기재 |
| 558 | 워터파크 | 인스파이어 스플래시 베이 | 주소 미기재 |
| 560 | 워터파크 | 중흥 골드스파 워터락 | 주소 미기재 |
| 562 | 워터파크 | 파라다이스 스파도고 | 주소 미기재 |
| 565 | 워터파크 | 풍세관광농원 워터파크 | 주소 미기재 |
| 204 | 눈썰매 | 김해 가야테마파크 눈썰매장 | 경상남도 김해시 가야테마길 161 (어방동) |
| 209 | 눈썰매 | 천안상록리조트 눈썰매장 | 충청남도 천안시 동남구 수신면 수신로 576 |
| 499 | 눈썰매 | 곤지암리조트 눈썰매장 | 경기 광주시 도척면 도척윗로 278 (리조트 주소) |
| 500 | 눈썰매 | 구미 낙동강 스노우파크 | 주소 미기재 |
| 501 | 눈썰매 | 김포 사계절썰매장 | 경기도 김포시 월곶면 용강로13번길 38 |
| 502 | 눈썰매 | 대관령 눈꽃마을 눈썰매장 | 주소 미기재 |
| 504 | 눈썰매 | 모나용평 눈썰매장 | 주소 미기재 |
| 505 | 눈썰매 | 모둘자리 눈썰매장 | 강원 홍천군 서석면 검산길 147-19 |
| 507 | 눈썰매 | 삼국유사테마파크 눈썰매장 | 주소 미기재 |
| 508 | 눈썰매 | 수승대 눈썰매장 | 주소 미기재 |
| 509 | 눈썰매 | 안산 사계절썰매장 | 주소 미기재 |
| 510 | 눈썰매 | 알펜시아 슬라이딩파크 | 강원특별자치도 평창군 대관령면 솔봉로 325, 홀리데이 리조트 202동 앞 |
| 511 | 눈썰매 | 양주 눈꽃축제 눈썰매장 | 주소 미기재 |
| 513 | 눈썰매 | 엘리시안 강촌 눈썰매장 | 주소 미기재 |
| 514 | 눈썰매 | 여의도한강공원 눈썰매장 | 서울 영등포구 여의도동 82-9 수영장 내(지번, 행사 지도에는 82-3으로 표시되어 검수 필요) |
| 515 | 눈썰매 | 옥토끼우주센터 눈썰매장 | 인천 강화군 불은면 강화동로 403 |
| 516 | 눈썰매 | 웰리힐리파크 눈썰매장 | 주소 미기재 |
| 517 | 눈썰매 | 자수정동굴나라 눈썰매장 | 주소 미기재 |
| 518 | 눈썰매 | 잠원한강공원 눈썰매장 | 주소 미기재 |
| 519 | 눈썰매 | 청양 알프스마을 눈썰매장 | 충남 청양군 정산면 천장호길 223-35 |
| 520 | 눈썰매 | 평창 겨울나라 눈썰매장 | 주소 미기재 |
| 521 | 눈썰매 | 하이원 스노우월드 | 주소 미기재 |
| 522 | 눈썰매 | 한국잠사플레이팜 눈썰매장 | 주소 미기재 |
| 523 | 눈썰매 | 휘닉스 평창 스노우빌리지 | 주소 미기재 |
| 1 | 아이스스케이팅 | 강릉 아이스아레나 | 강원특별자치도 강릉시 수리골길 102 (포남동) |
| 4 | 아이스스케이팅 | 고양어울림누리내 얼음마루빙상장 | 경기도 고양시 덕양구 어울림로 33 (성사동) |
| 5 | 아이스스케이팅 | 과천시민회관빙상장 | 경기도 과천시 통영로 5 (중앙동) |
| 6 | 아이스스케이팅 | 광교복합체육센터(빙상장) | 경기도 수원시 영통구 광교호수로 151 (하동) |
| 8 | 아이스스케이팅 | 남구 빙상장(청사) | 부산광역시 남구 백운포로 110 (용호동) |
| 9 | 아이스스케이팅 | 남선공원 빙상장 | 대전광역시 서구 남선로 66 (탄방동) |
| 10 | 아이스스케이팅 | 대구실내빙상장 | 대구광역시 북구 고성로 191 (고성동3가) |
| 11 | 아이스스케이팅 | 대구제2빙상장 | 대구광역시 동구 이노밸리로36길 7 (각산동) |
| 12 | 아이스스케이팅 | 반다비 빙상장 | 세종특별자치시 수목원로 94 (세종동) |
| 18 | 아이스스케이팅 | 성산스포츠센터빙상장 | 경상남도 창원시 성산구 창이대로 888 (남양동) |
| 20 | 아이스스케이팅 | 시민스포츠센터빙상장 | 경상남도 김해시 김해대로 2060 (내동) |
| 24 | 아이스스케이팅 | 이순신빙상•체육관 | 충청남도 아산시 남부로 370-42 (풍기동) |
| 25 | 아이스스케이팅 | 이천선수촌 컬링장 | 경기도 이천시 신둔면 석동로 167 |
| 26 | 아이스스케이팅 | 진천선수촌 빙상장 | 충청북도 진천군 광혜원면 선수촌로 105 |
| 30 | 아이스스케이팅 | 태릉선수촌 빙상장 | 서울특별시 노원구 화랑로 727 (공릉동) |
| 194 | 아이스스케이팅 | 그랜드하얏트 서울 아이스링크 | 서울특별시 용산구 소월로 322 (한남동) |
| 526 | 아이스스케이팅 | 고양 어울림누리 얼음마루 | 주소 미기재 |
| 527 | 아이스스케이팅 | 김해 시민스포츠센터 빙상장 | 주소 미기재 |
| 532 | 아이스스케이팅 | 세종 반다비 빙상장 | 주소 미기재 |
| 535 | 아이스스케이팅 | 유앤아이센터 빙상장 | 경기도 화성시 병점구 태안로 145 |
| 536 | 아이스스케이팅 | 의창스포츠센터 빙상장 | 주소 미기재 |
| 537 | 아이스스케이팅 | 이순신빙상장 | 주소 미기재 |
| 162 | 레일바이크 | 강촌레일파크경강레일바이크 | 강원특별자치도 춘천시 남산면 서백길 57 |
| 92 | 해수욕장 | 오봉산해수욕장 | 충청남도 보령시 오천면 원산도리 |
| 130 | 해수욕장 | 하저해수욕장 (하저리 해수욕장) | 경상북도 영덕군 강구면 하저리 |
| 246 | 해수욕장 | 비진도해수욕장 | 경상남도 통영시 한산면 비진리 |
| 248 | 해수욕장 | 경정해수욕장 | 경상북도 영덕군 축산면 영덕대게로 1726 |
| 262 | 해수욕장 | 도구해수욕장 | 경상북도 포항시 남구 동해면 일월로81번길 |
| 266 | 해수욕장 | 화진해수욕장 | 경상북도 포항시 북구 송라면 동해대로3218번길 34-4 |
| 289 | 해수욕장 | 배낭기미해수욕장 | 전남광주통합특별시 신안군 흑산면 진리 586-18 |
| 300 | 해수욕장 | 금일 명사십리해수욕장 | 전남광주통합특별시 완도군 금일읍 금일로 886 |
| 394 | 해수욕장 | 가진진해수욕장 | 주소 미기재 |
| 398 | 해수욕장 | 공현진2리해수욕장 | 주소 미기재 |
| 401 | 해수욕장 | 대진5리해수욕장 | 주소 미기재 |
| 404 | 해수욕장 | 문암진2리해수욕장 | 주소 미기재 |
| 405 | 해수욕장 | 문암캠핑장해수욕장 | 주소 미기재 |
| 411 | 해수욕장 | 송지호오토캠핑장해수욕장 | 주소 미기재 |
| 417 | 해수욕장 | 켄싱턴리조트해수욕장 | 주소 미기재 |
| 418 | 해수욕장 | 화진포 콘도해수욕장 | 주소 미기재 |
| 421 | 해수욕장 | 망상리조트해수욕장 | 주소 미기재 |
| 429 | 해수욕장 | 오분(간이)해수욕장 | 주소 미기재 |
| 434 | 해수욕장 | 한재밑해수욕장 | 주소 미기재 |
| 437 | 해수욕장 | 남애3해수욕장 | 주소 미기재 |
| 440 | 해수욕장 | 원포해수욕장 | 주소 미기재 |
| 441 | 해수욕장 | 지  경해수욕장 | 주소 미기재 |
| 444 | 해수욕장 | 죽림해수욕장 | 주소 미기재 |
| 445 | 해수욕장 | 학동흑진주몽돌해수욕장 | 주소 미기재 |
| 446 | 해수욕장 | 함목해수욕장 | 주소 미기재 |
| 473 | 해수욕장 | 홍도해수욕장 | 주소 미기재 |
| 477 | 해수욕장 | 유림(거문도)해수욕장 | 주소 미기재 |
| 478 | 해수욕장 | 송이도해수욕장 | 주소 미기재 |
| 483 | 해수욕장 | 신지 동고해수욕장 | 주소 미기재 |
| 484 | 해수욕장 | 약산 가사해수욕장 | 주소 미기재 |
| 486 | 해수욕장 | 청산 지리해수욕장 | 주소 미기재 |
| 487 | 해수욕장 | 관매도해수욕장 | 전남 진도군 조도면 관매도길 93 |
| 494 | 해수욕장 | 곰섬해수욕장 | 주소 미기재 |
