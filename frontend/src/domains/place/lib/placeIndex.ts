import { cache } from 'react';
import type { PlaceDetailData, PlacePage } from '../types/placeApi.type';

function apiOrigin() {
  const configured = process.env.OUTPICK_PLACE_BUILD_API_URL?.trim();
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
  for (let page = 0; ; page++) {
    const places = await publicPlaceData<PlacePage>(`/api/v1/places?page=${page}&size=${size}&sort=name`);
    if (!places || !places.items.length) break;
    for (const place of places.items) {
      if (Number.isSafeInteger(place.id) && place.id > 0 && place.name?.trim() && !place.name.startsWith('[데모]')) {
        ids.add(place.id);
      }
    }
    if ((page + 1) * size >= places.totalElements) break;
  }
  return [...ids].sort((a, b) => a - b);
});

export const getIndexablePlace = cache(async (id: string) => {
  if (!/^[1-9]\d*$/.test(id) || !Number.isSafeInteger(Number(id))) return null;
  const place = await publicPlaceData<PlaceDetailData>(`/api/v1/places/${id}`);
  if (!place?.name?.trim() || place.name.startsWith('[데모]')) return null;
  return { ...place, name: place.name.trim() };
});
