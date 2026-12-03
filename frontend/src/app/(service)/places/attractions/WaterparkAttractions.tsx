'use client';

import { useState } from 'react';
import Link from 'next/link';
import { useSearchParams } from 'next/navigation';
import { Waves } from 'lucide-react';
import { useQuery } from '@tanstack/react-query';
import { apiClient } from '@/shared/lib/http/apiClient';
import { usePlaceDetail } from '@/domains/place/hooks/usePlaces';
import { safeHttpUrl } from '@/domains/place/lib/placeLinks';
import { getWaterparkFacilities } from '@/domains/place/lib/waterparkFacilities';
import type { PlaceEvidence } from '../detail/_components/CategoryPlaceDetails';

const filters = ['전체', '실내', '실외'] as const;

export default function WaterparkAttractions() {
  const params = useSearchParams();
  const raw = params.getAll('id');
  const id = raw.length === 1 && /^[1-9]\d*$/.test(raw[0]) ? Number(raw[0]) : NaN;
  const detail = usePlaceDetail(id);
  const isWaterpark = !!detail.data?.activities.some(activity => activity.activityTypeName === '워터파크');
  const research = useQuery({
    queryKey: ['place-research-details', id],
    enabled: isWaterpark,
    staleTime: 60_000,
    queryFn: async ({ signal }) => (await apiClient.get<PlaceEvidence[]>(`/api/v1/places/${id}/research-details`, { signal })).data,
  });
  const [filter, setFilter] = useState<(typeof filters)[number]>('전체');
  const homepage = safeHttpUrl(detail.data?.homepage ?? null);
  const facilities = getWaterparkFacilities(detail.data?.name ?? null, research.data ?? []);
  const shown = filter === '전체' ? facilities : facilities.filter(facility => facility.environment === filter || facility.environment === '실내·실외');

  if (!Number.isSafeInteger(id) || detail.isError || detail.isSuccess && !isWaterpark) {
    return <main className="mx-auto max-w-3xl p-6"><h1 className="text-xl font-bold">워터파크를 찾을 수 없어요</h1>
      <Link className="mt-3 block text-indigo-700 underline" href="/explore/">장소 탐색</Link></main>;
  }
  if (!detail.data) return <p className="p-6" role="status">시설 정보를 불러오고 있어요.</p>;

  return <main className="mx-auto max-w-4xl space-y-6 px-5 py-8 sm:px-8">
    <Link className="text-sm font-semibold text-indigo-700" href={`/places/detail/?id=${id}`}>← 장소 상세로 돌아가기</Link>
    <header className="rounded-2xl bg-[#F3F0FF] p-5 sm:p-7">
      <p className="mb-2 text-sm text-[#5f5485]">{detail.data.name}</p>
      <h1 className="text-2xl font-bold text-[#17172B] sm:text-3xl">어트랙션 둘러보기</h1>
    </header>
    {facilities.length > 0 && <div className="flex flex-wrap gap-2" role="group" aria-label="시설 환경">
      {filters.map(item => <button type="button" key={item} onClick={() => setFilter(item)} aria-pressed={item === filter}
        className="rounded-full bg-slate-100 px-4 py-2 text-sm font-semibold text-slate-700 aria-pressed:bg-[#F3F0FF] aria-pressed:text-indigo-700">{item}</button>)}
    </div>}
    {research.isPending && facilities.length === 0 ? <p role="status">시설 목록을 불러오고 있어요.</p>
      : research.isError && facilities.length === 0 ? <p role="alert">시설 목록을 불러오지 못했어요. <button type="button" className="underline" onClick={() => void research.refetch()}>다시 시도</button></p>
        : shown.length > 0 ? <ul className="divide-y divide-slate-200 rounded-2xl border border-slate-200 px-4 sm:px-6">
          {shown.map(facility => {
            const source = safeHttpUrl(facility.source ?? null);
            return <li key={`${facility.environment}:${facility.name}`} className="flex gap-4 py-5">
              <span className="grid size-11 shrink-0 place-items-center rounded-xl bg-[#F3F0FF] text-indigo-700"><Waves aria-hidden="true" size={21} /></span>
              <div className="min-w-0">
                <h2 className="text-base font-bold text-[#17172B]">{facility.name}</h2>
                <p className="mt-1 text-sm text-slate-600">{[facility.environment, facility.kind].filter(Boolean).join(' · ')}</p>
                {facility.height && <p className="mt-1 text-sm">신장 제한 {facility.height}</p>}
                {facility.capacity && <p className="mt-1 text-sm">탑승 인원 {facility.capacity}</p>}
                {facility.operation && <p className="mt-1 text-sm">{facility.operation}</p>}
                {facility.note && <p className="mt-1 text-sm">{facility.note}</p>}
                {source && <a href={source} target="_blank" rel="noopener noreferrer" className="mt-2 inline-block text-xs text-indigo-700 underline">시설 자료 출처 ↗</a>}
              </div>
            </li>;
          })}
        </ul> : <p className="rounded-2xl bg-slate-50 p-5 text-sm text-slate-600">
          {facilities.length ? '이 조건에 맞는 시설 정보가 없어요.' : '등록된 세부 시설 정보가 없어요. 방문 전 시설 운영과 탑승 조건을 공식 안내에서 확인해 주세요.'}
        </p>}
    {homepage && <a href={homepage} target="_blank" rel="noopener noreferrer" className="inline-flex rounded-lg border border-indigo-200 px-4 py-2 text-sm font-semibold text-indigo-700">공식 홈페이지 ↗</a>}
  </main>;
}
