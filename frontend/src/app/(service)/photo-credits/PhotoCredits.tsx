'use client';

import Link from 'next/link';
import { useState } from 'react';
import { useSearchParams } from 'next/navigation';
import { useQuery } from '@tanstack/react-query';
import { getPlaceDetail, getPlacePage } from '@/domains/place/api/placeApi';
import { getPlacePhoto } from '@/domains/place/components/PlacePhoto/PlacePhoto';
import type { PlaceSummary } from '@/domains/place/types/placeApi.type';

function creditsFor(places: PlaceSummary[]) {
  return places.flatMap(place => {
    const photo = getPlacePhoto(place);
    return photo ? [{ id: place.id, name: place.name, photo }] : [];
  });
}

async function loadCredits(id: number, signal: AbortSignal) {
  if (id > 0) return creditsFor([await getPlaceDetail(id, signal)]);
  const credits = new Map<number, ReturnType<typeof creditsFor>[number]>();
  let page = 0;
  while (true) {
    const params = new URLSearchParams({ page: String(page), size: '50', sort: 'name' });
    const result = await getPlacePage(params, signal);
    for (const credit of creditsFor(result.items)) credits.set(credit.id, credit);
    if (!result.items.length || (page + 1) * result.size >= result.totalElements) break;
    page++;
  }
  return [...credits.values()];
}

export default function PhotoCredits() {
  const parameter = useSearchParams().get('place') ?? '';
  const id = /^\d+$/.test(parameter) && Number.isSafeInteger(Number(parameter)) ? Number(parameter) : 0;
  const [term, setTerm] = useState('');
  const query = useQuery({ queryKey: ['place-photo-credits', id], queryFn: ({ signal }) => loadCredits(id, signal), staleTime: 300_000 });
  const rows = query.data?.filter(({ name }) => (name ?? '').includes(term.trim()));
  return <>
    {id > 0 ? <Link href="/photo-credits/" className="text-sm text-indigo-700 underline">모든 장소의 이미지 출처 보기</Link>
      : <label className="block text-sm font-semibold">장소명으로 찾기
        <input type="search" value={term} onChange={e => setTerm(e.target.value)} className="mt-2 block w-full rounded-lg border border-slate-300 px-3 py-2" />
      </label>}
    {query.isPending && <p role="status" className="py-6">출처를 불러오는 중…</p>}
    {query.isError && <p role="alert" className="py-6">이미지 출처를 불러오지 못했습니다. <button onClick={() => void query.refetch()} className="underline">다시 시도</button></p>}
    {rows?.length === 0 && <p className="py-6">{term ? '검색 결과가 없습니다.' : '등록된 시설 사진 출처가 없습니다.'}</p>}
    <ul className="mt-4 divide-y divide-slate-200">{rows?.map(({ id: placeId, name, photo }) => <li key={placeId} className="py-4">
      <h2 className="font-semibold">{name}</h2>
      <p className="mt-1 break-words text-sm text-slate-600">{photo.attribution}</p>
      <div className="mt-2 flex flex-wrap gap-x-4 text-sm text-indigo-700 underline">
        <a href={photo.originalUrl ?? photo.url} target="_blank" rel="noopener noreferrer">사진 원본</a>
        <a href={photo.source} target="_blank" rel="noopener noreferrer">원본 출처</a>
        <a href={photo.licenseUrl} target="_blank" rel="noopener noreferrer">{photo.licenseLabel}</a>
      </div>
      {photo.checkedAt && <p className="mt-1 text-xs text-slate-600">출처 확인일 <time dateTime={photo.checkedAt}>{photo.checkedAt}</time></p>}
    </li>)}</ul>
  </>;
}
