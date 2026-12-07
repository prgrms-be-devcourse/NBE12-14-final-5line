import { cache } from 'react';
import type { PlaceDetailData, PlaceSummary } from '../types/placeApi.type';

function apiOrigin() {
  const configured = process.env.OUTPICK_PLACE_BUILD_API_URL?.trim();
  if (!configured && process.env.NODE_ENV === 'production') {
    throw new Error('정적 장소 페이지를 생성하려면 OUTPICK_PLACE_BUILD_API_URL이 필요합니다.');
  }
  return configured || (process.env.NODE_ENV === 'development' ? 'http://localhost:8080' : '');
}

async function publicPlaceData<T>(path: string): Promise<T | null> {
  const origin = apiOrigin();
  if (!origin) return null;
  const response = await fetch(new URL(path, origin), {
    cache: process.env.NODE_ENV === 'development' ? 'no-store' : 'force-cache',
    signal: AbortSignal.timeout(10_000),
  });
  if (response.status === 404) return null;
  if (!response.ok) throw new Error(`장소 공개 API 응답 오류 (${response.status})`);
  return response.json() as Promise<T>;
}

export const getIndexablePlaceIds = cache(async () => {
  if (!apiOrigin()) return [];
  const ids = new Set<number>();
  const size = 50;
  let moreExpected = false;
  const seen = new Set<number>();
  for (let page = 0; ; page++) {
    const places = await publicPlaceData<{items: PlaceSummary[]; hasNext?: boolean; totalElements: number | null}>(`/api/v1/places?page=${page}&size=${size}&sort=name&includeTotal=false`);
    if (!places) throw new Error('공개 장소 목록을 조회할 수 없습니다.');
    if (!Array.isArray(places.items)) throw new Error('공개 장소 목록 형식이 올바르지 않습니다.');
    if (!places.items.length) {
      if (places.hasNext || moreExpected) {
        throw new Error('공개 장소 목록의 페이지 구성이 일치하지 않습니다.');
      }
      break;
    }
    for (const place of places.items) {
      if (!Number.isSafeInteger(place.id) || place.id <= 0 || !place.name?.trim() || seen.has(place.id)) {
        throw new Error('공개 장소 목록에 유효하지 않거나 중복된 장소가 있습니다.');
      }
      seen.add(place.id);
      if (!place.name.startsWith('[데모]')) {
        ids.add(place.id);
      }
    }
    moreExpected = places.hasNext === true;
    if (places.hasNext === false || (places.hasNext === undefined && places.totalElements !== null
        && (page + 1) * size >= places.totalElements)) break;
  }
  if (!ids.size && process.env.NODE_ENV === 'production') {
    throw new Error('정적 페이지로 생성할 공개 장소가 0개입니다.');
  }
  return [...ids].sort((a, b) => a - b);
});

export const getIndexablePlace = cache(async (id: string) => {
  if (!/^[1-9]\d*$/.test(id) || !Number.isSafeInteger(Number(id))) return null;
  const place = await publicPlaceData<PlaceDetailData>(`/api/v1/places/${id}`);
  if (!place?.name?.trim() || place.name.startsWith('[데모]') || place.id !== Number(id)) {
    if (process.env.NODE_ENV === 'production') {
      throw new Error(`공개 목록과 상세 정보가 일치하지 않습니다 (장소 ${id}).`);
    }
    return null;
  }
  return { ...place, name: place.name.trim() };
});
