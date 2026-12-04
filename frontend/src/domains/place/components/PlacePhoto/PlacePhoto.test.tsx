// @vitest-environment jsdom
import '../../../../../tests/setup-dom';
import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import PlacePhoto, { getPlacePhoto } from './PlacePhoto';

const place = { id: 1, name: '시설', address: null, latitude: null, longitude: null,
  representativeImage: 'https://tong.visitkorea.or.kr/cms/resource/1/123_image2_1.JPG',
  imageAttribution: '한국관광공사 TourAPI 제공 · 시설 사진', imageSourceUrl: 'https://www.data.go.kr/data/15101578/openapi.do', imageLicense: 'Type3' };

describe('장소 사진과 출처', () => {
  it('카드는 원본 사진을 표시하고 출처 페이지용 권리 정보를 보존한다', () => {
    render(<PlacePhoto place={place} />);
    const image = screen.getByRole('img', { name: '시설 시설 사진' });
    expect(image.getAttribute('src')).toBe(place.representativeImage);
    expect(image.getAttribute('loading')).toBe('lazy');
    expect(screen.queryByText(/©/)).toBeNull();
    expect(screen.queryByRole('link')).toBeNull();
    expect(getPlacePhoto(place)?.source).toBe(place.imageSourceUrl);
    expect(getPlacePhoto(place)?.licenseUrl).toContain('licenseType3');
  });

  it('곤지암의 교체 사진에 원본과 이용조건을 연결하고 다른 장소에는 적용하지 않는다', () => {
    const resort = { ...place, id: 175, name: '곤지암리조트 스키장', address: '경기도 광주시 도척면 도척윗로 278' };
    const photo = getPlacePhoto(resort);
    expect(photo?.url).toMatch(/^\/place-photos\/collected\/175-/);
    expect(photo?.originalUrl).toContain('3361903');
    expect(photo?.licenseLabel).toBe('공공누리 제3유형');
    expect(getPlacePhoto({ ...resort, address: '다른 주소' })?.url).toBe(place.representativeImage);
  });

  it('기존 HTTP 사진은 동일한 HTTPS 원본을 표시한다', () => {
    const oldUrl = place.representativeImage.replace('https:', 'http:');
    expect(getPlacePhoto({ ...place, representativeImage: oldUrl })?.url).toBe(place.representativeImage);
  });

  it('동명이 있는 주소 미등록 시설은 검토한 장소 ID에만 사진을 연결한다', () => {
    const facility = { ...place, name: '강문해수욕장', representativeImage: null };
    expect(getPlacePhoto({ ...facility, id: 379 })?.url).toContain('/Gangmun_Beach.jpg');
    expect(getPlacePhoto({ ...facility, id: 999 })).toBeNull();
  });

  it('시설 사진이 없거나 실패하면 종목별 기존 샘플을 표시한다', () => {
    const view = render(<PlacePhoto place={{ ...place, activityTypes: ['스키'] }} />);
    fireEvent.error(screen.getByRole('img'));
    expect(screen.queryByText('사진 없음')).toBeNull();
    expect(view.container.querySelector('.outpick-snow')).toBeTruthy();
    expect(screen.getByText('종목 예시 이미지')).toBeTruthy();
    view.rerender(<PlacePhoto place={{ ...place, representativeImage: null, activities: [{ activityTypeName: '워터파크' }] }} />);
    expect(view.container.querySelector('.outpick-water')).toBeTruthy();
  });

  it('공개 라이선스 사진은 확인한 장소와 주소가 일치할 때만 연결한다', () => {
    const facility = { ...place, name: '제주레일바이크', representativeImage: null,
      address: '제주특별자치도 제주시 구좌읍 용눈이오름로 641' };
    render(<PlacePhoto place={facility} />);
    expect(screen.getByRole('img').getAttribute('src')).toContain('/Jeju_Rail_Bike.jpg');
    expect(screen.queryByText('CC BY-SA 3.0')).toBeNull();
    expect(getPlacePhoto(facility)?.licenseUrl).toContain('creativecommons.org');
    expect(getPlacePhoto({ ...facility, address: '다른 주소' })).toBeNull();
  });

  it.each([1, 3])('제%s유형 사진의 저작권자와 이용조건은 출처 목록용으로 보존한다', type => {
    const item = { ...place, imageLicense: `Type${type}` };
    render(<PlacePhoto place={item} />);
    expect(getPlacePhoto(item)).toMatchObject({ attribution: place.imageAttribution, licenseLabel: `공공누리 제${type}유형` });
    expect(screen.queryByText(/한국관광공사/)).toBeNull();
    expect(screen.queryByText(`공공누리 제${type}유형`)).toBeNull();
  });

  it('권리정보가 없거나 허용하지 않은 이미지 URL이면 요청하지 않는다', () => {
    for (const patch of [{ imageLicense: null }, { imageAttribution: null }, { representativeImage: 'https://evil.example/image.jpg' },
      { representativeImage: place.representativeImage + '?key=secret' }, { imageSourceUrl: 'javascript:alert(1)' }]) {
      expect(getPlacePhoto({ ...place, ...patch })).toBeNull();
    }
  });

  it('장소 사진 URL이 바뀌면 이전 이미지의 실패 상태를 이어받지 않는다', () => {
    const view = render(<PlacePhoto place={place} />);
    fireEvent.error(screen.getByRole('img'));
    view.rerender(<PlacePhoto place={{ ...place, representativeImage: 'https://tong.visitkorea.or.kr/cms/resource/1/other.jpg' }} />);
    expect(screen.getByRole('img').getAttribute('src')).toContain('other.jpg');
  });
});
