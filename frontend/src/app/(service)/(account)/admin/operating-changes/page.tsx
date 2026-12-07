'use client';

import AdminOperatingChanges from '@/domains/admin/components/AdminOperatingChanges';
import AdminEvidenceRechecks from '@/domains/admin/components/AdminEvidenceRechecks';
import { adminWorkCountsQuery } from '@/domains/notification/queries/adminNotificationQueries';
import { useQuery } from '@tanstack/react-query';
import Link from 'next/link';
import { useSearchParams } from 'next/navigation';
import { Suspense } from 'react';

export default function Page() {
  return <Suspense fallback={<p role="status">검수 후보를 불러오고 있어요.</p>}><OperatingChangesRoute /></Suspense>;
}

function OperatingChangesRoute() {
  const params = useSearchParams();
  const { data: counts } = useQuery(adminWorkCountsQuery);
  const rawRecheck = params.get('recheckId');
  const recheckId = rawRecheck && /^[1-9]\d*$/.test(rawRecheck) && Number.isSafeInteger(Number(rawRecheck))
    ? Number(rawRecheck) : undefined;
  const showingRechecks = params.get('rechecks') === '1' || recheckId !== undefined;
  const rawId = params.get('placeId');
  const id = Number(rawId);
  const placeId = rawId && /^[1-9]\d*$/.test(rawId) && Number.isSafeInteger(id) ? id : undefined;
  const path = '/admin/operating-changes/';
  const tabClassName = '-mb-px inline-flex min-h-11 shrink-0 items-center gap-2 border-b-2 border-transparent px-3 py-2.5 text-sm font-semibold text-slate-600 hover:text-[#5942FF] focus-visible:outline-2 focus-visible:outline-[#5942FF] aria-[current=page]:border-[#5942FF] aria-[current=page]:text-[#5942FF] sm:px-4 sm:text-base';

  return <section className="mx-auto max-w-4xl space-y-5">
    <header className="space-y-4">
      <h1 className="text-3xl font-extrabold tracking-tight">운영 정보 검수</h1>
      <nav aria-label="운영 정보 검수 메뉴" className="flex gap-2 border-b border-slate-200 sm:gap-3">
        <Link href={path} className={tabClassName} aria-current={showingRechecks ? undefined : 'page'}>
          변경 감지 <PendingCount count={counts?.operatingReviewPlaces} unit="곳" />
        </Link>
        <Link href={`${path}?rechecks=1`} className={tabClassName} aria-current={showingRechecks ? 'page' : undefined}>
          재확인 목록 <PendingCount count={counts?.evidenceRecheckItems} unit="개" />
        </Link>
      </nav>
      <p className="text-sm text-slate-600">{showingRechecks
        ? '적용 기간이나 재확인 기한이 지난 항목을 검수해 주세요.'
        : '이전 값과 새 값을 비교해 주세요. 승인하면 해당 항목이 장소 상세에 반영돼요.'}</p>
    </header>
    {showingRechecks
      ? <AdminEvidenceRechecks key={recheckId ?? 'all'} recheckId={recheckId} pendingCount={counts?.evidenceRecheckItems} />
      : <AdminOperatingChanges key={placeId ?? 'all'} placeId={placeId} />}
  </section>;
}

function PendingCount({ count, unit }: { count?: number; unit: string }) {
  if (count === undefined) return null;
  return <span className="rounded-full bg-[#eeeaff] px-2 py-0.5 text-xs tabular-nums text-[#4338e8]">
    <span className="sr-only">대기 </span>{count}<span className="sr-only">{unit}</span>
  </span>;
}
