// @vitest-environment jsdom
import '../../../../../tests/setup-dom';
import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import PlacePhoto, { PlacePhotoCredit, getPlacePhoto } from './PlacePhoto';

const place = { id: 1, name: '시설', address: null, latitude: null, longitude: null,
  representativeImage: 'https://tong.visitkorea.or.kr/cms/resource/1/123_image2_1.JPG',
  imageAttribution: '한국관광공사 TourAPI 제공 · 시설 사진', imageSourceUrl: 'https://www.data.go.kr/data/15101578/openapi.do', imageLicense: 'Type3' };

describe('장소 사진과 출처', () => {
  it('원본 URL과 변경금지 이용조건·출처를 함께 표시한다', () => {
    render(<><PlacePhoto place={place} /><PlacePhotoCredit place={place} /></>);
    const image = screen.getByRole('img', { name: '시설 시설 사진' });
    expect(image.getAttribute('src')).toBe(place.representativeImage);
    expect(image.getAttribute('loading')).toBe('lazy');
    expect(screen.getByRole('link', { name: '사진 출처' }).getAttribute('href')).toBe(place.imageSourceUrl);
    expect(screen.getByRole('link', { name: '공공누리 제3유형' }).getAttribute('href')).toContain('licenseType3');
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

  it('시설 사진이 없거나 실패하면 종목별 AI 예시만 표시한다', () => {
    const view = render(<PlacePhoto place={{ ...place, activityTypes: ['스키'] }} />);
    fireEvent.error(screen.getByRole('img'));
    expect(screen.queryByText('사진 없음')).toBeNull();
    expect(view.container.querySelector('img')?.getAttribute('src')).toBe('/place-artwork/ski.jpg');
    expect(screen.getByText('AI 예시 이미지')).toBeTruthy();
    view.rerender(<PlacePhoto place={{ ...place, representativeImage: null, activities: [{ activityTypeName: '워터파크' }] }} />);
    expect(view.container.querySelector('img')?.getAttribute('src')).toBe('/place-artwork/waterpark.jpg');
  });

  it('공개 라이선스 사진은 확인한 장소와 주소가 일치할 때만 연결한다', () => {
    const facility = { ...place, name: '제주레일바이크', representativeImage: null,
      address: '제주특별자치도 제주시 구좌읍 용눈이오름로 641' };
    render(<><PlacePhoto place={facility} /><PlacePhotoCredit place={facility} /></>);
    expect(screen.getByRole('img').getAttribute('src')).toContain('/Jeju_Rail_Bike.jpg');
    expect(screen.getByRole('link', { name: 'CC BY-SA 3.0' }).getAttribute('href')).toContain('creativecommons.org');
    expect(getPlacePhoto({ ...facility, address: '다른 주소' })).toBeNull();
  });

  it.each([1, 3])('간략 표기에서 제공기관명으로 출처를 연결하고 제%s유형을 표시한다', type => {
    render(<PlacePhotoCredit place={{ ...place, imageLicense: `Type${type}` }} compact />);
    const source = screen.getByRole('link', { name: '© 한국관광공사' });
    expect(source.getAttribute('href')).toBe(place.imageSourceUrl);
    expect(source.getAttribute('title')).toBe(place.imageAttribution);
    expect(screen.queryByRole('link', { name: '사진 출처' })).toBeNull();
    expect(screen.getByRole('link', { name: `공공누리 제${type}유형` }).getAttribute('href')).toContain(`licenseType${type}`);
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
