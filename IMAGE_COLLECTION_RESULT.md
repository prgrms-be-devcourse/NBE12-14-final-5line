# OUTPICK 대표 사진 수집 결과

2026-12-03 · 로컬 공개 목록 API 및 장소 DB 스냅샷. 단위는 Place ID다. 실제 사진이란 서비스의 사진 선택 로직이 허용하는 시설 사진이며 카테고리 예시 이미지는 집계에서 제외했다.

| 공개 장소 | 개선 전 | 개선 후 |
| --- | ---: | ---: |
| 전체 | 553 | 553 |
| 실제 사진 | 337 | 394 |
| 예시 이미지 | 216 | 159 |
| 실제 사진 충족률 | 60.9% | 71.2% |

**신규 57곳, 교체 1곳.** 곤지암리조트 스키장(ID 175)은 한국관광공사가 제공하는 곤지암리조트 설경 사진으로 교체했다. 도척윗로 278과 사진 속 슬로프를 대조했다. 사진 촬영 연도는 확인되지 않았다. 기존 사진 기록은 보존했다.

## 라이선스와 적용 방식

| 라이선스 | 공개 반영 (교체 포함) | 공개 목록 밖 조사 확보 |
| --- | ---: | ---: |
| 공공누리 제1유형 | 36 | 44 |
| 공공누리 제3유형 | 22 | 15 |

- 공개 목록 553곳과 별도로 DB에만 있는 139곳을 구분했다. 이 중 기존 이미지가 빈 130곳을 조사해 59곳의 출처를 확보했다. 나머지 71곳은 보류했다. 비공개 장소 사진은 웹 정적 파일에 포함하지 않았다.
- 한국관광공사 TourAPI의 사진별 이용유형과 공공누리 개별 저작물 페이지를 확인했다. 공공기관 홈페이지에 있다는 이유만으로 사용 허가를 추정하지 않았다. 관광공사 사진은 제공자와 원본 사진 제목을 기록했다. 개별 촬영자가 별도로 명시되지 않은 경우 제공기관을 촬영자로 추정하지 않았다.
- 공식 장소명·도로명 또는 시군구, 지역·좌표·기존 관광지 식별자를 대조했다. 지명만 같은 다른 지역, 해수욕장과 주변 섬처럼 대상이 다른 사진은 보류했다. Wikimedia Commons 일부 요청은 호출 제한으로 확인하지 못했다.
- 공개 반영 파일은 원본 바이트 그대로 보존하며 제3유형 사진은 화면 비율에 맞춰 자르지 않는다. 서비스의 기존 이미지 우선순위와 로딩 실패 시 예시 이미지 표시를 유지한다. 권리 확인일은 촬영일이 아니다.
- 사진별 주소, 원본·출처·이용조건 링크, 제공자, 확인일, 관광 콘텐츠·사진 식별자는 [서비스 사진 목록](frontend/src/domains/place/lib/collectedPlacePhotos.json)에 기록했다. 카드·상세의 사진 주변과 기존 사진 출처 페이지에서 확인할 수 있다.
- 기존 사진 337곳은 서비스 선택 기준으로 집계했다. 기존 외부 이미지 전체의 가용성을 재검사한 수치는 아니다.

## 공개 반영 사진

| ID | 장소 | 출처 주소 | 제공자 및 사진명 | 라이선스 | 근거 |
| ---: | --- | --- | --- | --- | --- |
| 16 | 빙상경기장 | 전북특별자치도 전주시 완산구 백제대로 310 (중화산동2가) | 한국관광공사 TourAPI · 전주빙상경기장 (5) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/10/3066510_image2_1.jpg) |
| 17 | 선학국제빙상경기장 | 인천광역시 연수구 경원대로 526 (선학동) | 한국관광공사 TourAPI · N02063_인천_연수_선학국제빙상경기장(2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/18/3051918_image2_1.jpg) |
| 22 | 의성컬링센터 | 경상북도 의성군 의성읍 충효로 88 | 경상북도 의성군 · 의성컬링센터_2 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.kogl.or.kr/recommend/recommendDivView.do?recommendIdx=59268&division=img) · [원본](https://www.kogl.or.kr/upload_recommend/thumb_V/%ED%82%A4%EC%9B%8C%EB%93%9C%20%EC%A0%80%EC%9E%91%EB%AC%BC/%EA%B2%BD%EC%83%81%EB%B6%81%EB%8F%84%20%EC%9D%98%EC%84%B1%EA%B5%B0/%EC%9D%B4%EB%AF%B8%EC%A7%80/thum_1690517361165.jpg) |
| 175 | 곤지암리조트 스키장 | 경기도 광주시 도척면 도척윗로 278 | 한국관광공사 TourAPI · 곤지암리조트 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://access.visitkorea.or.kr/acm/detail.do?cotId=df28d1f5-22e9-4917-9f45-d7f9a2268c9e) · [원본](https://tong.visitkorea.or.kr/cms/resource/03/3361903_image2_1.jpg) |
| 381 | 금진해수욕장 | 강원특별자치도 강릉시 옥계면 헌화로 271 | 한국관광공사 TourAPI · 강원_강릉_금진해변 (1) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/95/3374295_image2_1.JPG) |
| 382 | 도직해수욕장 | 강원특별자치도 강릉시 옥계면 도직리 | 한국관광공사 TourAPI · 강원_강릉_도직해변 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/82/3069082_image2_1.jpg) |
| 383 | 등명해수욕장 | 강원특별자치도 강릉시 강동면 정동진리 490-1 | 한국관광공사 TourAPI · 등명해변(등명해수욕장) (6) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/53/3016053_image2_1.jpg) |
| 384 | 사천해수욕장 | 강원특별자치도 강릉시 사천면 해안로 877 | 한국관광공사 TourAPI · 강릉시_사천해변(사천해수욕장) (2).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/81/4120381_image2_1.jpg) |
| 385 | 송정해수욕장 | 강원특별자치도 강릉시 창해로 118 (송정동) | 한국관광공사 TourAPI · 강릉시_송정해변 (3).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/76/4120376_image2_1.jpg) |
| 386 | 순긋해수욕장 | 강원특별자치도 강릉시 해안로 678 (안현동) | 한국관광공사 TourAPI · 강릉_순긋해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/19/3516819_image2_1.jpg) |
| 387 | 안목해수욕장 | 강원특별자치도 강릉시 창해로14번길 20-1 | 한국관광공사 TourAPI · 강릉_안목해변 (2).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/42/4145142_image2_1.jpg) |
| 388 | 안인해수욕장 | 강원특별자치도 강릉시 강동면 안인진리 | 한국관광공사 TourAPI · 강릉_안인해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/07/3516907_image2_1.jpg) |
| 389 | 염전해수욕장 | 강원특별자치도 강릉시 강동면 염전길 171 | 한국관광공사 TourAPI · 강원_강릉_염전해변 (5).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/68/4136368_image2_1.jpg) |
| 390 | 영진해수욕장 | 강원특별자치도 강릉시 연곡면 영진리 | 한국관광공사 TourAPI · 강릉시_영진해변 (4).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/62/4120462_image2_1.jpg) |
| 391 | 옥계해수욕장 | 강원특별자치도 강릉시 옥계면 금진솔밭길 104-32 | 한국관광공사 TourAPI · 강원_강릉_옥계해변 (2).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/16/4152316_image2_1.jpg) |
| 393 | 하평해수욕장 | 강원특별자치도 강릉시 사천면 진리해변길 155 | 한국관광공사 TourAPI · 강릉시_하평해변(강릉) (5).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/60/4120560_image2_1.jpg) |
| 395 | 거진11리해수욕장 | 강원특별자치도 고성군 거진읍 거진리 | 한국관광공사 TourAPI · 강원고성_거진11리해변 (6) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/27/3515827_image2_1.jpg) |
| 396 | 거진1리해수욕장 | 강원특별자치도 고성군 거진읍 거진1리 | 한국관광공사 TourAPI · 강원_고성_거진1리해변 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/09/3374409_image2_1.JPG) |
| 397 | 공현진1리해수욕장 | 강원특별자치도 고성군 죽왕면 | 한국관광공사 TourAPI · 강원_고성_공현진1리해변 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/44/3374444_image2_1.JPG) |
| 400 | 대진1리해수욕장 | 강원특별자치도 고성군 현내면 한나루로4길 1 | 한국관광공사 TourAPI · 강원_고성_대진1리해변 (4).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/72/4165572_image2_1.jpg) |
| 402 | 마차진해수욕장 | 강원특별자치도 고성군 현내면 금강산로 416 | 한국관광공사 TourAPI · 강원_고성_마차진해변 (1).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/23/4165523_image2_1.jpg) |
| 407 | 봉수대해수욕장 | 강원특별자치도 고성군 죽왕면 오호리 | 한국관광공사 TourAPI · 고성_봉수대해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/14/3517214_image2_1.jpg) |
| 409 | 삼포해수욕장 | 강원특별자치도 고성군 죽왕면 삼포해변길 15-4 | 한국관광공사 TourAPI · 고성_삼포해변 (3) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/87/3516787_image2_1.jpg) |
| 413 | 자작도해수욕장 | 강원특별자치도 고성군 죽왕면 자작도선사길 | 한국관광공사 TourAPI · 고성_자작도해변 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/53/3517253_image2_1.jpg) |
| 419 | 노봉해수욕장 | 강원특별자치도 동해시 망상동 | 한국관광공사 TourAPI · 노봉해변 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/44/3070144_image2_1.jpg) |
| 420 | 망상해수욕장 | 강원특별자치도 동해시 동해대로 6270-10 | 한국관광공사 TourAPI · 망상해변 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource_photo/21/3544321_image2_1.jpg) |
| 422 | 어달해수욕장 | 강원특별자치도 동해시 일출로 284 (어달동) | 한국관광공사 TourAPI · 강원_동해시_어달해변 (5).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/42/4127942_image2_1.jpg) |
| 423 | 추암해수욕장 | 강원특별자치도 동해시 촛대바위길 26 | 한국관광공사 TourAPI · 강원_동해시_추암해변 (6).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/88/4127988_image2_1.jpg) |
| 424 | 덕산해수욕장 | 강원특별자치도 삼척시 근덕면 덕산해변길 114 | 한국관광공사 TourAPI · 강원_삼척시_덕산해변 (2).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/98/4123498_image2_1.jpg) |
| 425 | 맹방해수욕장 | 강원특별자치도 삼척시 근덕면 맹방해변로 228-239 | 한국관광공사 TourAPI · 강원_삼척시_맹방해변 (5).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/13/4123513_image2_1.jpg) |
| 426 | 문암해수욕장 | 강원특별자치도 삼척시 근덕면 초곡길 340 | 한국관광공사 TourAPI · 문암해변 (21) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/02/3342102_image2_1.jpg) |
| 427 | 부남해수욕장 | 강원특별자치도 삼척시 근덕면 부남해변길 | 한국관광공사 TourAPI · 부남해수욕장_03 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/26/608826_image2_1.jpg) |
| 428 | 상맹방해수욕장 | 강원특별자치도 삼척시 근덕면 상맹방길 | 한국관광공사 TourAPI · 상맹방해변 (5) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/91/3071091_image2_1.jpg) |
| 430 | 임원해수욕장 | 강원특별자치도 삼척시 원덕읍 임원리 | 한국관광공사 TourAPI · 임원해변 (3) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/08/3071008_image2_1.jpg) |
| 432 | 증산해수욕장 | 강원특별자치도 삼척시 증산동 | 한국관광공사 TourAPI · 강원_삼척_증산해변_4.jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/22/4060722_image2_1.jpg) |
| 433 | 하맹방해수욕장 | 강원특별자치도 삼척시 근덕면 하맹방길 | 한국관광공사 TourAPI · 하맹방해변 (3) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/34/3071034_image2_1.jpg) |
| 435 | 외옹치해수욕장 | 강원특별자치도 속초시 해오름로 83 (대포동) | 한국관광공사 TourAPI · 속초시_외옹치해변 (4).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/99/4120699_image2_1.jpg) |
| 436 | 갯마을해수욕장 | 강원특별자치도 양양군 현남면 남애리 600-14 | 한국관광공사 TourAPI · 양양_갯마을해수욕장 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/78/3387378_image2_1.JPG) |
| 439 | 동호해수욕장 | 강원특별자치도 양양군 손양면 동호리 141-26 | 한국관광공사 TourAPI · 양양_동호해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/50/3518250_image2_1.jpg) |
| 443 | 와현모래숲해수욕장 | 경상남도 거제시 일운면 와현해변길 | 한국관광공사 TourAPI · 거제_와현모래숲해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/74/3519174_image2_1.jpg) |
| 448 | 상주은모래비치해수욕장 | 경상남도 남해군 상주면 상주로 17 | 한국관광공사 TourAPI · 상주은모래비치 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/00/3583200_image2_1.jpg) |
| 453 | 봉길대왕암해수욕장 | 경상북도 경주시 양북면 봉길해안길 | 한국관광공사 TourAPI · 경주_봉길대왕암해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/13/3538413_image2_1.jpg) |
| 457 | 서포리해수욕장 | 인천광역시 옹진군 덕적면 서포리 | 인천광역시 · 서포리해수욕장 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.kogl.or.kr/recommend/recommendDivView.do?recommendIdx=32552&division=img) · [원본](https://www.kogl.or.kr/upload_recommend/thumb_V/%EC%A7%80%EC%97%AD%EB%B3%84%EA%B4%80%EA%B4%91%EC%A7%80/%EC%9D%B8%EC%B2%9C%EA%B4%91%EC%97%AD%EC%8B%9C/%EC%9D%B8%EC%B2%9C%EA%B4%80%EA%B4%91/tg_143.jpg) |
| 458 | 수기해수욕장 | 인천광역시 옹진군 북도면 시도로86번길 291-49 | 한국관광공사 TourAPI · 인천_옹진_수기해변 (3).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/46/4132546_image2_1.jpg) |
| 460 | 이일레해수욕장 | 인천광역시 옹진군 승봉도 | 인천광역시 · 승봉도-이일레해수욕장 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.kogl.or.kr/recommend/recommendDivView.do?recommendIdx=29514&division=img) · [원본](https://www.kogl.or.kr/upload_recommend/thumb_V/%EC%A7%80%EC%97%AD%EB%B3%84%EA%B4%80%EA%B4%91%EC%A7%80/%EC%9D%B8%EC%B2%9C%EA%B4%91%EC%97%AD%EC%8B%9C/%EC%9D%B8%EC%B2%9C%ED%88%AC%EC%96%B4/t_1327.jpg) |
| 467 | 돈목해수욕장 | 전남광주통합특별시 신안군 도초면 우이도리 | 한국관광공사 TourAPI · 신안_우이도 돈목해수욕장 (5).jpg | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/76/4072376_image2_1.jpg) |
| 468 | 백길해수욕장 | 전남광주통합특별시 신안군 자은면 유각리 | 한국관광공사 TourAPI · 신안_자은 백길해수욕장 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/64/3558964_image2_1.jpg) |
| 469 | 분계해수욕장 | 전남광주통합특별시 신안군 자은면 자은서부2길 669 | 한국관광공사 TourAPI · 신안_자은 분계해수욕장 (5) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/67/3559167_image2_1.jpg) |
| 470 | 신도해수욕장 | 전남광주통합특별시 신안군 하의면 신도길 163 | 한국관광공사 TourAPI · 신안_신도해변 (2).jpg | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/16/4054216_image2_1.jpg) |
| 471 | 추포해수욕장 | 전남광주통합특별시 신안군 암태면 추엽길 58-59 | 한국관광공사 TourAPI · 신안_추포해변 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/91/3559591_image2_1.jpg) |
| 472 | 하트해수욕장 | 전남광주통합특별시 신안군 비금면 하누넘해수욕장길 247 | 한국관광공사 TourAPI · 신안_하트해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/42/3572142_image2_1.jpg) |
| 475 | 무슬목해수욕장 | 전남광주통합특별시 여수시 돌산읍 돌산로 2876 | 한국관광공사 TourAPI · 여수_무슬목해변 (5) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/02/3521002_image2_1.jpg) |
| 488 | 금갑해수욕장 | 전남광주통합특별시 진도군 의신면 금갑길 206-6 | 한국관광공사 TourAPI · 금갑해변 (5) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/21/3381321_image2_1.JPG) |
| 489 | 신전해수욕장 | 전남광주통합특별시 진도군 조도면 조도대로 115-19 | 한국관광공사 TourAPI · 진도_신전해변 (3).jpeg | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/36/4110036_image2_1.jpeg) |
| 506 | 비발디파크 스노위랜드 | 강원특별자치도 홍천군 서면 한치골길 262 | 한국관광공사 TourAPI · 대명 비발디파크 스노위랜드 (20) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/92/3043292_image2_1.jpg) |
| 531 | 부산실내빙상장 | 부산광역시 북구 금곡대로46번길 50 (덕천동) | 한국관광공사 TourAPI · 부산북구실내빙상장 (4) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/14/3080314_image2_1.JPG) |
| 552 | 설악 워터피아 | 강원특별자치도 속초시 미시령로2983번길 111 (장사동) | 한국관광공사 TourAPI · 속초_한화리조트 설악 워터피아 (8) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/68/3588768_image2_1.JPG) |
| 564 | 파크하비오 워터킹덤 | 서울특별시 송파구 송파대로 111 (문정동, 파크하비오) | 한국관광공사 TourAPI · 송파파크하비오워터킹덤워터파크&찜질스파_5 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/56/3096556_image2_1.jpg) |

## 공개 목록 밖에서 확보한 출처 · 서비스 미반영

| ID | 장소 | 출처 주소 | 제공자 및 사진명 | 라이선스 | 근거 |
| ---: | --- | --- | --- | --- | --- |
| 54 | 두곡해수욕장야영장 | 경상남도 남해군 남면 당항리 | 한국관광공사 TourAPI · 두곡해수욕장야영장_캠핑장1 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/54/2746954_image2_1.jpg) |
| 65 | 백도해수욕장오토캠핑장 | 강원특별자치도 고성군 죽왕면 문암항길 133 | 한국관광공사 TourAPI · 백도해수용장오토캠핑장_데크2 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/28/2729228_image2_1.JPG) |
| 539 | 강동 워터파크 (구 블루원) | 경상북도 경주시 보불로 391 (천군동) | 한국관광공사 TourAPI · 블루원 워터파크 (13) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/73/3326673_image2_1.jpg) |
| 571 | 상주은모래비치 | 경상남도 남해군 상주면 상주로 17 | 한국관광공사 TourAPI · 상주은모래비치 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/00/3583200_image2_1.jpg) |
| 572 | 남애1리해수욕장 | 강원특별자치도 양양군 현남면 화상해안길 245 | 한국관광공사 TourAPI · 양양군_남애1리해수욕장 (4).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/36/4120436_image2_1.jpg) |
| 573 | 두곡월포해수욕장 | 경상남도 남해군 남면 당항리 | 한국관광공사 TourAPI · 남해_두곡해수욕장 (6) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/52/3554852_image2_1.jpg) |
| 574 | 칠포해수욕장 | 경상북도 포항시 북구 흥해읍 해안로 | 한국관광공사 TourAPI · 포항_칠포해수욕장 (3) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/50/3528350_image2_1.jpg) |
| 575 | 오보해수욕장 | 경상북도 영덕군 영덕읍 대부리 | 한국관광공사 TourAPI · 영덕_오보해수욕장 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/95/3590495_image2_1.jpg) |
| 579 | 고래불해수욕장 | 경상북도 영덕군 병곡면 병곡리 | 한국관광공사 TourAPI · 영덕_고래불해수욕장 (3) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/47/3515947_image2_1.jpg) |
| 580 | 송정해수욕장 | 부산광역시 해운대구 송정동 712-2 | 한국관광공사 TourAPI · 부산_송정해수욕장 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/23/3495923_image2_1.jpg) |
| 582 | 봉평해수욕장 | 경상북도 울진군 죽변면 봉평리 | 한국관광공사 TourAPI · 경북_울진군_봉평해수욕장 (5).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/57/4124957_image2_1.jpg) |
| 585 | 함덕해수욕장 | 제주특별자치도 제주시 조천읍 조함해안로 519-10 | 한국관광공사 TourAPI · 함덕 서우봉 해변 (함덕해수욕장) (1) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/08/3354608_image2_1.jpg) |
| 589 | 명사해수욕장 | 경상남도 거제시 남부면 명사해수욕장길 | 한국관광공사 TourAPI · 경남_거제_명사해수욕장 (5).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/88/4142288_image2_1.jpg) |
| 591 | 금능해수욕장 | 제주특별자치도 제주시 한림읍 금능길 119-10 | 한국관광공사 TourAPI · 금능해수욕장 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource_photo/18/3515418_image2_1.jpg) |
| 594 | 후포해수욕장 | 경상북도 울진군 후포면 삼율리 | 한국관광공사 TourAPI · 후포해수욕장 (8) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/92/3038292_image2_1.JPG) |
| 595 | 안목해수욕장 | 강원특별자치도 강릉시 창해로14번길 20-1 | 한국관광공사 TourAPI · 강릉_안목해변 (2).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/42/4145142_image2_1.jpg) |
| 596 | 월포해수욕장 | 경상북도 포항시 북구 청하면 해안로2308번길 | 한국관광공사 TourAPI · 포항_월포해수욕장 (8) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/31/3528331_image2_1.jpg) |
| 599 | 구산해수욕장 | 경상북도 울진군 기성면 기성로 108 | 한국관광공사 TourAPI · 구산해수욕장 (12) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/71/3039171_image2_1.JPG) |
| 600 | 협재해수욕장 | 제주특별자치도 제주시 한림읍 한림로 329-10 | 한국관광공사 TourAPI · 제주_협재해수욕장_외부4.JPG | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/69/4107969_image2_1.JPG) |
| 602 | 용화해수욕장 | 강원특별자치도 삼척시 근덕면 용화리 | 한국관광공사 TourAPI · 삼척_용화해변 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/34/3561034_image2_1.jpg) |
| 604 | 나곡해수욕장 | 경상북도 울진군 나실길 20-20 | 한국관광공사 TourAPI · 경북_울진_나곡해수욕장(15) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/77/3060777_image2_1.JPG) |
| 605 | 외옹치해수욕장 | 강원특별자치도 속초시 해오름로 83 (대포동) | 한국관광공사 TourAPI · 속초시_외옹치해변 (4).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/99/4120699_image2_1.jpg) |
| 606 | 진하해수욕장 | 울산광역시 울주군 서생면 진하해변길 77 | 한국관광공사 TourAPI · 진하해수욕장 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/32/3060632_image2_1.jpg) |
| 608 | 정동진해수욕장 | 강원특별자치도 강릉시 강동면 정동진리 303-1 | 한국관광공사 TourAPI · 정동진해변 (4) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/81/3534481_image2_1.jpg) |
| 610 | 인구해수욕장 | 강원특별자치도 양양군 현남면 인구항길 12 | 한국관광공사 TourAPI · 양양_인구해수욕장 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/40/3518040_image2_1.jpg) |
| 611 | 후정해수욕장 | 경상북도 울진군 죽변면 후정2길 67 | 한국관광공사 TourAPI · 울진_후정해수욕장 (5) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/05/3576605_image2_1.jpg) |
| 612 | 덕포해수욕장 | 경상남도 거제시 덕포5길 32-4 | 한국관광공사 TourAPI · 덕포해수욕장 (1) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/41/3372341_image2_1.JPG) |
| 613 | 맹방해수욕장 | 강원특별자치도 삼척시 근덕면 맹방해변로 228-239 | 한국관광공사 TourAPI · 강원_삼척시_맹방해변 (5).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/13/4123513_image2_1.jpg) |
| 616 | 송지호해수욕장 | 강원특별자치도 고성군 죽왕면 오호리 | 한국관광공사 TourAPI · 고성_송지호 해수욕장 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/10/3516810_image2_1.jpg) |
| 621 | 영진해수욕장 | 강원특별자치도 강릉시 연곡면 영진리 | 한국관광공사 TourAPI · 강릉시_영진해변 (4).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/62/4120462_image2_1.jpg) |
| 624 | 코난해변 | 제주특별자치도 제주시 구좌읍 행원리 | 한국관광공사 TourAPI · 코난해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/07/3408207_image2_1.png) |
| 626 | 일산해수욕장 | 울산광역시 동구 해수욕장10길 18 | 한국관광공사 TourAPI · 울산_일산해수욕장(울산) (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/45/3528445_image2_1.jpg) |
| 630 | 망상해수욕장 | 강원특별자치도 동해시 동해대로 6270-10 | 한국관광공사 TourAPI · 망상해변 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource_photo/21/3544321_image2_1.jpg) |
| 631 | 광진해수욕장 | 강원특별자치도 양양군 현남면 광진리 | 한국관광공사 TourAPI · 양양_광진해수욕장 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/61/3518261_image2_1.jpg) |
| 635 | 자작도해수욕장 | 강원특별자치도 고성군 죽왕면 자작도선사길 | 한국관광공사 TourAPI · 고성_자작도해변 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/53/3517253_image2_1.jpg) |
| 636 | 어달해수욕장 | 강원특별자치도 동해시 일출로 284 (어달동) | 한국관광공사 TourAPI · 강원_동해시_어달해변 (5).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/42/4127942_image2_1.jpg) |
| 639 | 곽지해수욕장 | 제주특별자치도 제주시 애월읍 곽지리 1565 | 한국관광공사 TourAPI · 곽지해수욕장 (곽지과물해변) (5) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/27/3053127_image2_1.jpg) |
| 640 | 남호해수욕장 | 경상북도 영덕군 남정면 남호리 | 한국관광공사 TourAPI · 영덕_남호해수욕장 (3) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/34/3515934_image2_1.jpg) |
| 642 | 증산해수욕장 | 강원특별자치도 삼척시 증산동 | 한국관광공사 TourAPI · 강원_삼척_증산해변_4.jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/22/4060722_image2_1.jpg) |
| 644 | 흥남해수욕장 | 경상남도 거제시 장목면 흥남길 46 | 한국관광공사 TourAPI · 경남_거제_흥남해수욕장 (1) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/89/3039989_image2_1.JPG) |
| 645 | 와현모래숲해변 | 경상남도 거제시 일운면 와현해변길 | 한국관광공사 TourAPI · 거제_와현모래숲해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/74/3519174_image2_1.jpg) |
| 647 | 봉수대해수욕장 | 강원특별자치도 고성군 죽왕면 오호리 | 한국관광공사 TourAPI · 고성_봉수대해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/14/3517214_image2_1.jpg) |
| 648 | 장사해수욕장 | 경상북도 영덕군 남정면 장사리 | 한국관광공사 TourAPI · 영덕_장사해수욕장 (5) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/43/3515943_image2_1.jpg) |
| 649 | 망치몽돌해수욕장 | 경상남도 거제시 일운면 망치3길 3 | 한국관광공사 TourAPI · 거제_망치몽돌해수욕장 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/43/3519343_image2_1.jpg) |
| 651 | 화순금모래해수욕장 | 제주특별자치도 서귀포시 안덕면 화순해안로 | 한국관광공사 TourAPI · 제주_서귀포_화순금모래 해변(1) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/40/3023840_image2_1.jpg) |
| 652 | 대진해수욕장 | 경상북도 영덕군 영해면 영덕대게로 2840 | 한국관광공사 TourAPI · 경북_영덕_대진해수욕장 (9) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/42/3042742_image2_1.JPG) |
| 658 | 구룡포해수욕장 | 경상북도 포항시 남구 구룡포읍 호미로426번길 6 | 한국관광공사 TourAPI · 경북_포항_구룡포해수욕장 (9) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/10/3042810_image2_1.jpg) |
| 659 | 구조라해수욕장 | 경상남도 거제시 일운면 구조라리 | 한국관광공사 TourAPI · 거제_구조라해수욕장 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/11/3519211_image2_1.jpg) |
| 660 | 기성망양해수욕장 | 경상북도 울진군 기성면 망양리 | 한국관광공사 TourAPI · 울진_기성망양해수욕장 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/72/3576572_image2_1.jpg) |
| 661 | 김녕해수욕장 | 제주특별자치도 제주시 구좌읍 구좌해안로 237 | 한국관광공사 TourAPI · 제주_김녕해수욕장_2.JPG | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/81/4107981_image2_1.JPG) |
| 668 | 사천진해수욕장 | 강원특별자치도 강릉시 사천면 진리해변길 111 | 한국관광공사 TourAPI · 사천진해수욕장 | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource_photo/04/4118604_image2_1.jpg) |
| 670 | 설리해수욕장 | 경상남도 남해군 미조면 미송로303번길 48-1 | 한국관광공사 TourAPI · 경남_남해_설리 해수욕장 (2) | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/26/3339026_image2_1.jpg) |
| 675 | 어달해변 | 강원특별자치도 동해시 일출로 284 (어달동) | 한국관광공사 TourAPI · 강원_동해시_어달해변 (5).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/42/4127942_image2_1.jpg) |
| 678 | 영진해변 | 강원특별자치도 강릉시 연곡면 영진리 | 한국관광공사 TourAPI · 강릉시_영진해변 (4).jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/62/4120462_image2_1.jpg) |
| 679 | 오도1리해수욕장 | 경상북도 포항시 북구 흥해읍 오도리314-1 | 한국관광공사 TourAPI · 포항_오도1리해수욕장 (6) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/17/3528317_image2_1.jpg) |
| 681 | 용화해변 | 강원특별자치도 삼척시 근덕면 용화리 | 한국관광공사 TourAPI · 삼척_용화해변 (1) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/34/3561034_image2_1.jpg) |
| 683 | 월정리해수욕장 | 제주특별자치도 제주시 구좌읍 해맞이해안로 485 | 한국관광공사 TourAPI · 제주특별자치도_제주시_월정리해수욕장_외부_1.jpg | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/84/4075284_image2_1.jpg) |
| 688 | 천하몽돌해수욕장 | 경상남도 남해군 미조면 송정리 1379 | 한국관광공사 TourAPI · 천하몽돌해수욕장_4 | [공공누리 제3유형](https://www.kogl.or.kr/info/licenseType3.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/26/2755226_image2_1.jpg) |
| 689 | 코난해변(행원해변) | 제주특별자치도 제주시 구좌읍 행원리 | 한국관광공사 TourAPI · 코난해변 (2) | [공공누리 제1유형](https://www.kogl.or.kr/info/licenseType1.do) | [출처](https://www.data.go.kr/data/15101578/openapi.do) · [원본](https://tong.visitkorea.or.kr/cms/resource/07/3408207_image2_1.png) |

## 미확보 및 보류

아래 장소는 장소 식별·사진 원본·재이용 조건을 모두 충족하는 대표 사진을 확정하지 못했다. 검색에서 찾은 링크는 사용 허락을 확인하기 전까지 서비스에 쓰지 않는다. 공개 장소는 기존 카테고리 예시를 유지한다.

| ID | 장소 | 노출 | 추가 검토 근거 |
| ---: | --- | --- | --- |
| 1 | 강릉 아이스아레나 | 공개 | 허가·장소 일치 확인 필요 |
| 3 | 강릉하키센터 | 공개 | 허가·장소 일치 확인 필요 |
| 4 | 고양어울림누리내 얼음마루빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 5 | 과천시민회관빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 6 | 광교복합체육센터(빙상장) | 공개 | 허가·장소 일치 확인 필요 |
| 7 | 남구 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 8 | 남구 빙상장(청사) | 공개 | 허가·장소 일치 확인 필요 |
| 9 | 남선공원 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 10 | 대구실내빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 11 | 대구제2빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 12 | 반다비 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 13 | 별내클린센터(별내아이스링크) | 공개 | 허가·장소 일치 확인 필요 |
| 14 | 북구문화빙상센터-부산실내빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 15 | 분당올림픽스포츠센터 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 18 | 성산스포츠센터빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 19 | 스피드스케이팅경기장 | 공개 | 허가·장소 일치 확인 필요 |
| 20 | 시민스포츠센터빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 21 | 안양실내빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 24 | 이순신빙상•체육관 | 공개 | 허가·장소 일치 확인 필요 |
| 25 | 이천선수촌 컬링장 | 공개 | 허가·장소 일치 확인 필요 |
| 26 | 진천선수촌 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 27 | 춘천송암스포츠타운 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 28 | 탄천종합운동장체육회관빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 29 | 태릉선수촌 국제스케이트장 | 공개 | 허가·장소 일치 확인 필요 |
| 30 | 태릉선수촌 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 92 | 오봉산해수욕장 | 공개 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 129611 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/80/4118780_image2_1.jpg) |
| 130 | 하저해수욕장 (하저리 해수욕장) | 공개 | 허가·장소 일치 확인 필요 |
| 132 | 해수욕장펜션 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 162 | 강촌레일파크경강레일바이크 | 공개 | 허가·장소 일치 확인 필요 |
| 180 | 에덴밸리리조트 스키장 | 공개 | 허가·장소 일치 확인 필요 |
| 194 | 그랜드하얏트 서울 아이스링크 | 공개 | 허가·장소 일치 확인 필요 |
| 204 | 김해 가야테마파크 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 209 | 천안상록리조트 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 246 | 비진도해수욕장 | 공개 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 127106 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/02/3557702_image2_1.jpg) |
| 248 | 경정해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 262 | 도구해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 266 | 화진해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 289 | 배낭기미해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 300 | 금일 명사십리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 354 | 휘닉스 블루캐니언 | 공개 | 허가·장소 일치 확인 필요 |
| 355 | 알펜시아 오션700 | 공개 | 허가·장소 일치 확인 필요 |
| 362 | 스플라스 리솜 | 공개 | 허가·장소 일치 확인 필요 |
| 375 | 태릉국제스케이트장 | 공개 | 허가·장소 일치 확인 필요 |
| 380 | 경포대해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 392 | 주문진해변해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 394 | 가진진해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 398 | 공현진2리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 399 | 교암리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 401 | 대진5리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 403 | 명파리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 404 | 문암진2리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 405 | 문암캠핑장해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 406 | 반암리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 408 | 봉포리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 410 | 삼포2리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 411 | 송지호오토캠핑장해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 412 | 아야진리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 414 | 천진리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 415 | 청간리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 416 | 초도리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 417 | 켄싱턴리조트해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 418 | 화진포 콘도해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 421 | 망상리조트해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 429 | 오분(간이)해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 431 | 장호해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 434 | 한재밑해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 437 | 남애3해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 440 | 원포해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 441 | 지  경해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 442 | 농소해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 444 | 죽림해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 445 | 학동흑진주몽돌해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 446 | 함목해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 450 | 사량도 대항해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 451 | 관성해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 452 | 나정해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 454 | 오류해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 455 | 전촌해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 456 | 떼뿌루해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 459 | 옹암해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 461 | 장골해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 465 | 홀통해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 466 | 율포솔밭해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 473 | 홍도해수욕장 | 공개 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 126300 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/13/4054813_image2_1.jpg) |
| 474 | 만성리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 476 | 웅천해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 477 | 유림(거문도)해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 478 | 송이도해수욕장 | 공개 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 1382445 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/57/4137157_image2_1.jpg) |
| 479 | 보길 예송해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 480 | 보길 중리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 481 | 보길 통리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 482 | 생일 금곡해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 483 | 신지 동고해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 484 | 약산 가사해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 485 | 청산 신흥해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 486 | 청산 지리해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 487 | 관매도해수욕장 | 공개 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 127549 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/31/2824531_image2_1.jpg) |
| 492 | 이호해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 494 | 곰섬해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 497 | 방주골(백리포)해수욕장 | 공개 | 허가·장소 일치 확인 필요 |
| 499 | 곤지암리조트 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 500 | 구미 낙동강 스노우파크 | 공개 | 허가·장소 일치 확인 필요 |
| 501 | 김포 사계절썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 502 | 대관령 눈꽃마을 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 503 | 뚝섬한강공원 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 504 | 모나용평 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 505 | 모둘자리 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 507 | 삼국유사테마파크 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 508 | 수승대 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 509 | 안산 사계절썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 510 | 알펜시아 슬라이딩파크 | 공개 | 허가·장소 일치 확인 필요 |
| 511 | 양주 눈꽃축제 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 512 | 에버랜드 스노우 버스터 | 공개 | 허가·장소 일치 확인 필요 |
| 513 | 엘리시안 강촌 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 514 | 여의도한강공원 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 515 | 옥토끼우주센터 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 516 | 웰리힐리파크 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 517 | 자수정동굴나라 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 518 | 잠원한강공원 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 519 | 청양 알프스마을 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 520 | 평창 겨울나라 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 521 | 하이원 스노우월드 | 공개 | 허가·장소 일치 확인 필요 |
| 522 | 한국잠사플레이팜 눈썰매장 | 공개 | 허가·장소 일치 확인 필요 |
| 523 | 휘닉스 평창 스노우빌리지 | 공개 | 허가·장소 일치 확인 필요 |
| 526 | 고양 어울림누리 얼음마루 | 공개 | 허가·장소 일치 확인 필요 |
| 527 | 김해 시민스포츠센터 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 528 | 목동 실내빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 529 | 별내커뮤니티센터 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 530 | 부산 남구빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 532 | 세종 반다비 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 533 | 송암스포츠타운 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 534 | 신세계 센텀시티 아이스링크 | 공개 | 허가·장소 일치 확인 필요 |
| 535 | 유앤아이센터 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 536 | 의창스포츠센터 빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 537 | 이순신빙상장 | 공개 | 허가·장소 일치 확인 필요 |
| 538 | 전주 화산체육관 빙상경기장 | 공개 | 허가·장소 일치 확인 필요 |
| 540 | 금호리조트 제주 아쿠아나 | 공개 | 허가·장소 일치 확인 필요 |
| 541 | 금호리조트 화순 아쿠아나 | 공개 | 허가·장소 일치 확인 필요 |
| 542 | 김해 롯데워터파크 | 공개 | 허가·장소 일치 확인 필요 |
| 543 | 더위크앤 아쿠아벤처 | 공개 | 허가·장소 일치 확인 필요 |
| 544 | 디오션 워터파크 | 공개 | 허가·장소 일치 확인 필요 |
| 545 | 라이프스포츠 수원 워터파크 | 공개 | 허가·장소 일치 확인 필요 |
| 546 | 라테라스 리조트 워터파크 | 공개 | 허가·장소 일치 확인 필요 |
| 547 | 롯데리조트 부여 아쿠아가든 | 공개 | 허가·장소 일치 확인 필요 |
| 548 | 모나 용평 워터파크 | 공개 | 허가·장소 일치 확인 필요 |
| 549 | 배다골테마파크 워터파크 | 공개 | 허가·장소 일치 확인 필요 |
| 550 | 비발디파크 오션월드 | 공개 | 허가·장소 일치 확인 필요 |
| 551 | 뽀로로 아쿠아빌리지 | 공개 | 허가·장소 일치 확인 필요 |
| 553 | 소노문 단양 오션플레이 | 공개 | 허가·장소 일치 확인 필요 |
| 554 | 신북온천 리조트 | 공개 | 허가·장소 일치 확인 필요 |
| 555 | 아일랜드 캐슬 | 공개 | 허가·장소 일치 확인 필요 |
| 556 | 아쿠와조이 | 공개 | 허가·장소 일치 확인 필요 |
| 557 | 울산대공원 아쿠아시스 | 공개 | 허가·장소 일치 확인 필요 |
| 558 | 인스파이어 스플래시 베이 | 공개 | 허가·장소 일치 확인 필요 |
| 559 | 제주신화월드 신화워터파크 | 공개 | 허가·장소 일치 확인 필요 |
| 560 | 중흥 골드스파 워터락 | 공개 | 허가·장소 일치 확인 필요 |
| 562 | 파라다이스 스파도고 | 공개 | 허가·장소 일치 확인 필요 |
| 563 | 파라다이스시티 씨메르 | 공개 | 허가·장소 일치 확인 필요 |
| 565 | 풍세관광농원 워터파크 | 공개 | 허가·장소 일치 확인 필요 |
| 566 | 하이원 워터월드 | 공개 | 허가·장소 일치 확인 필요 |
| 567 | 하도어촌체험휴양마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 568 | 거진어촌체험휴양마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 569 | 정자해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 570 | 법환포구 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 576 | 월령포구 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 577 | 구계항 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 578 | 주전몽돌해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 128200 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/42/3014942_image2_1.jpg) |
| 581 | 항도몽돌해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 129491 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/20/3561420_image2_1.jpg) |
| 583 | 문암2리해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 126788 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/80/4165580_image2_1.jpg) |
| 584 | 보목해안 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 586 | 학동흑진주몽돌해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 587 | 판포포구 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 588 | 하도해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2704435 [후보 원본](https://tong.visitkorea.or.kr/cms/resource_photo/24/3591024_image2_1.jpg) |
| 590 | 감지해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 592 | 창포리 해안 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 593 | 비진도해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 127106 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/02/3557702_image2_1.jpg) |
| 597 | 신창해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 598 | 대탄해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 601 | 봉수항 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 603 | 천하몽돌해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 607 | 하트해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2723767 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/41/3572141_image2_1.jpg) |
| 609 | 한섬해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 614 | 화진해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 615 | 신남해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 127730 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/85/3070885_image2_1.jpg) |
| 617 | 두미도 남구 어촌체험휴양마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 618 | 매물도 해안 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 619 | 연동어촌체험휴양마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 620 | 경정리 소방파제 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 622 | 하저해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 623 | 송도해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 625 | 축산항 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 627 | 오류고아라해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 129161 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/46/3034246_image2_1.jpg) |
| 628 | 거일리 해안 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 629 | 석동방파제 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 632 | 조도어촌체험휴양마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 633 | 경정2리 해안 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 634 | 장사어촌체험휴양마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 637 | 비화항 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 638 | 장호어촌체험휴양마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 641 | 나정고운모래해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 128679 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/82/3538582_image2_1.jpg) |
| 643 | 대부방파제 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 646 | 남애3리해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 650 | 이가리해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 653 | 대탄방파제 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 654 | 청간해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 126789 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/96/3516896_image2_1.jpg) |
| 655 | 갈남어촌체험휴양마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 656 | 거일1리 어촌마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 657 | 경정해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 662 | 내수전몽돌해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 1932815 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/80/3465380_image2_1.jpg) |
| 663 | 두모마을 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2630959 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/51/4072151_image2_1.jpg) |
| 664 | 법환포구 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2738728 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/11/3550911_image2_1.jpg) |
| 665 | 보목해안 일대 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 666 | 봉포해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 125692 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/36/3516836_image2_1.jpg) |
| 667 | 비화항 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2774729 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/69/3503969_image2_1.jpg) |
| 669 | 석동방파제 인근 해안 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 671 | 송대말등대 인근 해안 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 672 | 신남항 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2716754 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/86/3345486_image2_1.jpg) |
| 673 | 신창간이해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 674 | 아야진해수욕장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 125684 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/03/4109203_image2_1.jpg) |
| 676 | 연대도 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 126600 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/56/3558456_image2_1.jpg) |
| 677 | 영도 하늘전망대 인근 해안 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 680 | 오류고아라해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 129161 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/46/3034246_image2_1.jpg) |
| 682 | 월령포구 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2742297 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/79/3553679_image2_1.jpg) |
| 684 | 윤돌섬 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 685 | 이가리간이해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2912950 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/21/4056621_image2_1.jpg) |
| 686 | 장호항 해양레저체험장 | 공개 목록 밖 | 허가·장소 일치 확인 필요 |
| 687 | 지경리해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 3569951 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/20/3534320_image2_1.jpg) |
| 690 | 통구미몽돌해변 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 127602 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/17/3575317_image2_1.jpg) |
| 691 | 판포포구 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2785869 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/61/3352661_image2_1.jpg) |
| 692 | 학포해안 | 공개 목록 밖 | 허가·장소 일치 확인 필요 · 관광 콘텐츠 2614704 [후보 원본](https://tong.visitkorea.or.kr/cms/resource/43/3575343_image2_1.jpg) |

## 검증 결과

- 공개 API 스냅샷 553건을 서비스에서 사용하는 사진 선택 함수에 입력해 실제 사진 394건, 예시 이미지 159건을 확인했다. 신규 자산 58개가 해당 장소에서 선택되는지 검사하고, 다운로드 원본과 바이트 단위로 대조한 뒤 이미지 디코딩을 확인했다.
- 프런트엔드 테스트 48개 파일, 250개 테스트 통과. 프로덕션 빌드 및 공개 API·사이트맵·정적 페이지 553건 대조 통과.
