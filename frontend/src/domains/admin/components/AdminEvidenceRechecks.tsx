'use client';

import { useInfiniteQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import Link from 'next/link';
import { adminEvidenceRechecksKey, completeLegacyRecheck, getEvidenceRechecks } from '../api/adminEvidenceRecheckApi';
import type { Recheck } from '../api/adminEvidenceRecheckApi';
import { adminWorkCountsKey } from '@/domains/notification/queries/adminNotificationQueries';
import { evidenceFactLabel } from './AdminPlaceReview/AdminEvidenceFields';
import { placeSecondaryButton } from './adminPlaceStyles';
import ReviewPlaceHomepageLink from './ReviewPlaceHomepageLink';

const ageLabels: Record<string, string> = { ADULT: '성인', CHILD: '소인', YOUTH: '청소년', SENIOR: '경로' };
const dayLabels: Record<string, string> = {
  WEEKDAY: '평일', WEEKEND: '주말', HOLIDAY: '공휴일',
  WEEKEND_HOLIDAY: '주말·공휴일', SATURDAY_HOLIDAY: '토요일·공휴일',
};
const unitLabels: Record<string, string> = { PERSON: '1인 기준', VEHICLE: '차량당', EQUIPMENT: '장비당', GROUP: '단체' };

function priceDescription({ priceConditions }: Recheck['task']) {
  if (!priceConditions) return '';
  const { dayType, ageBand, seasonLabel, durationMinutes, useCount, passengerCount, priceUnit, equipmentType } = priceConditions;
  return [dayType && (dayLabels[dayType] ?? dayType), ageBand && (ageLabels[ageBand] ?? ageBand),
    seasonLabel, durationMinutes && `${durationMinutes}분`, useCount && `${useCount}회`,
    passengerCount && `${passengerCount}인승`, priceUnit && (unitLabels[priceUnit] ?? priceUnit), equipmentType]
    .filter(Boolean).join(' · ');
}

export default function AdminEvidenceRechecks({ recheckId, pendingCount }: { recheckId?: number; pendingCount?: number }) {
  const client = useQueryClient();
  const list = useInfiniteQuery({
    queryKey: [...adminEvidenceRechecksKey, recheckId],
    queryFn: ({ pageParam, signal }) => getEvidenceRechecks(recheckId, pageParam, signal),
    initialPageParam: undefined as number | undefined,
    getNextPageParam: page => page.nextBeforeId ?? undefined,
    refetchOnMount: 'always',
  });
  const complete = useMutation({
    mutationFn: completeLegacyRecheck,
    onSuccess: () => Promise.all([
      client.invalidateQueries({ queryKey: adminEvidenceRechecksKey }),
      client.invalidateQueries({ queryKey: adminWorkCountsKey }),
    ]),
  });
  const items = list.data?.pages.flatMap(page => page.items) ?? [];
  const uniqueItems = new Map(items.map(item => [item.task.id, item]));
  const places = Map.groupBy(uniqueItems.values(), item => item.task.placeId);
  return <div className="space-y-5">
    {pendingCount !== undefined && <p className="text-sm text-slate-600">검수 대기 {pendingCount}개</p>}
    {recheckId !== undefined && <Link className={placeSecondaryButton} href="/admin/operating-changes/?rechecks=1">전체 재확인 목록</Link>}
    {list.isPending && <p role="status">재확인 항목을 불러오고 있어요.</p>}
    {list.isError && <p role="alert">재확인 항목을 불러오지 못했어요.{' '}
      <button type="button" className="underline" onClick={() => void list.refetch()}>다시 시도</button>
    </p>}
    {list.isSuccess && !items.length && <p role="status">{recheckId ? '이 항목은 이미 처리되었거나 재확인 대상이 아니에요.' : '재확인할 항목이 없어요.'}</p>}
    {[...places].map(([placeId, group]) => (
      <article key={placeId} aria-labelledby={`recheck-place-${placeId}`} className="rounded-xl border border-slate-200 bg-white">
        <header className="flex flex-wrap items-baseline justify-between gap-x-3 px-5 py-4">
          <div className="flex min-w-0 items-center gap-1">
            <h2 id={`recheck-place-${placeId}`} className="text-lg font-bold">{group[0].task.placeName ?? `장소 #${placeId}`}</h2>
            <ReviewPlaceHomepageLink homepage={group[0].task.homepage} placeName={group[0].task.placeName ?? `장소 #${placeId}`} />
          </div>
          <p className="text-sm text-slate-600">재확인 {group.length}건</p>
        </header>
        <ul>{group.map(item => <RecheckRow key={item.task.id} item={item}
          completing={complete.isPending} complete={complete.mutate} />)}</ul>
      </article>
    ))}
    {complete.isError && <p role="alert">재확인 상태를 변경하지 못했어요.</p>}
    {list.hasNextPage && <button className={placeSecondaryButton} type="button" disabled={list.isFetching}
      onClick={() => void list.fetchNextPage()}>더 보기</button>}
  </div>;
}

function RecheckRow({ item: { task, reason }, completing, complete }: {
  item: Recheck; completing: boolean; complete: (id: number) => void;
}) {
  const label = task.kind === 'PRICE' ? task.label ?? '요금'
    : task.fieldKey ? evidenceFactLabel(task.fieldKey) : '기존 운영 안내';
  const anchor = task.kind === 'OPERATING' ? 'admin-place-evidence'
    : `review-${task.kind.toLowerCase()}-${task.entityId}`;
  const conditions = priceDescription(task);
  const value = task.kind === 'PRICE' ? task.previousValue?.replace(/^(\d+)원$/, (_, amount) =>
    `${Number(amount).toLocaleString('ko-KR')}원`) : task.previousValue;
  const deadlines = [
    task.validUntil && `적용 종료일 ${task.validUntil}`,
    task.reviewDueAt && `재확인 기한 ${task.reviewDueAt.replace('T', ' ').slice(0, 16)} (KST)`,
  ].filter(Boolean).join(' · ');
  return <li className="space-y-2 border-t border-slate-200 px-5 py-4">
    <h3 className="font-semibold">{label}</h3>
    {conditions && <p className="text-sm text-slate-600">{conditions}</p>}
    {value && <p className="whitespace-pre-line break-words text-sm text-slate-700">
      이전 {task.kind === 'PRICE' ? '요금' : '안내'} {value}
      {task.checkedAt && <> · <time dateTime={task.checkedAt}>{task.checkedAt.slice(0, 10)}</time> 확인</>}
    </p>}
    <p className="text-sm text-slate-700">{reason}</p>
    {deadlines && <p className="text-xs text-slate-600">{deadlines}</p>}
    <div className="flex flex-wrap gap-2">
      <Link className={placeSecondaryButton} href={`/admin/places/detail/?id=${task.placeId}#${anchor}`}>
        {task.kind === 'OPERATING' ? '항목별 검수 열기' : '이 항목 검수하기'}
      </Link>
      {task.kind === 'OPERATING' && <button type="button" className={placeSecondaryButton}
        disabled={completing} onClick={() => complete(task.id)}>항목별 검수 전환 완료</button>}
    </div>
  </li>;
}
