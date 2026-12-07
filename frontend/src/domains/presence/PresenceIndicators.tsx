'use client';

import { useEffect, useSyncExternalStore } from 'react';
import { Users } from 'lucide-react';
import { serverSnapshot, snapshot, startPresence, subscribe, viewPlace } from './presence';

export function PresenceConnection() { useEffect(startPresence, []); return null; }

export function GlobalPresence() {
  const { active } = useSyncExternalStore(subscribe, snapshot, serverSnapshot);
  if (!active) return null;
  return <span className="inline-flex items-center gap-1.5 whitespace-nowrap text-[11px] font-medium text-slate-600" title="현재 화면을 열어 둔 브라우저 수">
    <span aria-hidden="true" className="size-1.5 rounded-full bg-emerald-600" />
    <span className="hidden sm:inline">현재</span> {active.toLocaleString('ko-KR')}개 브라우저 탐색 중
  </span>;
}

export function PlacePresence({ id }: { id: number }) {
  useEffect(() => viewPlace(id), [id]);
  const { place } = useSyncExternalStore(subscribe, snapshot, serverSnapshot);
  if (!place || place.id !== id) return null;
  return <section aria-label="장소 조회 현황" className="mt-3">
    <p title="이 브라우저를 포함합니다" className="flex items-center gap-1.5 text-[13px] font-medium text-[#5942ff]">
      <Users size={15} aria-hidden="true" />지금 {place.active.toLocaleString('ko-KR')}개의 브라우저에서 보고 있어요
    </p>
    <dl className="mt-3 grid grid-cols-3 gap-3 border-t border-slate-200 pt-2.5">
      {([['오늘 조회수',place.today], ['누적 조회수',place.total], ['즐겨찾기',place.favorites]] as const).map(([label,value]) =>
        <div key={label}><dt className="text-xs text-slate-600">{label}</dt><dd className="mt-0.5 text-base font-semibold tabular-nums">{value.toLocaleString('ko-KR')}</dd></div>)}
    </dl>
  </section>;
}
