'use client';

import { loginForCurrentPage } from '@/domains/member/components/authReturn';
import { createContext, useContext, useEffect, useId, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import type { FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import Link from 'next/link';
import { useCurrentMember } from '@/domains/member/hooks/useCurrentMember';
import { submitPlaceReport } from '@/domains/place/api/placeReportApi';
import { myPlaceReportsKey } from '@/domains/place/queries/placeReportQueries';

const button = 'rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold hover:bg-slate-50 disabled:opacity-50';

type ReportField = '요금' | '운영시간';
const reportFields = { '요금': 'report-price', '운영시간': 'report-hours' } as const;
const CanReport = createContext(false);

export function ReportSectionProvider({ children }: { children: ReactNode }) {
  const member = useCurrentMember();
  return <CanReport.Provider value={member.isSuccess && (!member.data || member.data.role === 'USER')}>{children}</CanReport.Provider>;
}

export function ReportFieldLink({ field }: { field: ReportField }) {
  if (!useContext(CanReport)) return null;
  return <a className="inline-flex min-h-9 items-center text-xs font-medium text-slate-600 underline underline-offset-4" href={`#${reportFields[field]}`}>{field} 오류 제보</a>;
}

function reportFieldFromHash(): ReportField | undefined {
  return (Object.keys(reportFields) as ReportField[]).find(field => '#' + reportFields[field] === window.location.hash);
}

export default function PlaceReportForm({ placeId }: { placeId: number }) {
  const member = useCurrentMember();
  const [target, setTarget] = useState<ReportField>();
  useEffect(() => {
    const read = () => setTarget(reportFieldFromHash());
    read();
    window.addEventListener('hashchange', read);
    return () => window.removeEventListener('hashchange', read);
  }, []);
  if (member.isPending || member.isError || member.data?.role === 'ADMIN') return null;
  const closeTarget = () => {
    if (reportFieldFromHash()) window.history.replaceState(window.history.state, '', window.location.pathname + window.location.search);
    setTarget(undefined);
  };
  return <div>
    <span id="report-price" className="block scroll-mt-28" /><span id="report-hours" className="block scroll-mt-28" />
    {!member.data
      ? <Link href={loginForCurrentPage(`/places/detail/?id=${placeId}`)} className={`${button} flex min-h-11 items-center justify-center text-center`}>로그인하고 오류 제보</Link>
      : <MemberPlaceReportForm key={`${member.data.id}:${placeId}`} memberId={member.data.id} placeId={placeId} target={target} closeTarget={closeTarget} />}
  </div>;
}

function MemberPlaceReportForm({ memberId, placeId, target, closeTarget }: { memberId: number; placeId: number; target?: ReportField; closeTarget: () => void }) {
  const queryClient = useQueryClient();
  const inputId = useId();
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState('');
  const [field, setField] = useState('기타');
  const [previousTarget, setPreviousTarget] = useState<ReportField>();
  if (target !== previousTarget) {
    setPreviousTarget(target);
    if (target) { setField(target); setOpen(true); }
  }
  const prefix = field === '기타' ? '' : `[${field}] `;
  const submission = useRef<{ value: string; key?: string } | null>(null);
  const report = useMutation({
    mutationFn: (value: string) => {
      if (submission.current?.value !== value) submission.current = { value, key: globalThis.crypto?.randomUUID?.() };
      return submitPlaceReport(placeId, value, submission.current.key);
    },
    onSuccess: () => {
      submission.current = null;
      closeTarget();
      setReason('');
      setField('기타');
      setOpen(false);
      void queryClient.invalidateQueries({ queryKey: myPlaceReportsKey(memberId) });
    },
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (reason.trim() && !report.isPending) report.mutate(prefix + reason.trim());
  }

  return (
    <div className="space-y-3">
      {!open && <button type="button" className={`${button} min-h-11 w-full`} onClick={() => {
        report.reset();
        setOpen(true);
      }}>장소 정보 오류 제보</button>}
      {open && (
        <form onSubmit={submit} className="space-y-2">
          <label className="block text-sm font-semibold">제보 항목
            <select value={field} disabled={report.isPending} onChange={event => setField(event.target.value)} className="mt-1 block w-full rounded-lg border border-slate-300 p-2">
              {['기타','운영시간','요금','주소·위치','시설·이용 조건'].map(option => <option key={option}>{option}</option>)}
            </select>
          </label>
          <label htmlFor={inputId} className="block text-sm font-semibold">오류 사유</label>
          <textarea id={inputId} className="w-full rounded-lg border border-slate-300 p-2 text-sm"
            value={reason} onChange={event => setReason(event.target.value)} maxLength={2000-prefix.length}
            required rows={4} disabled={report.isPending} />
          <div className="flex gap-2">
            <button type="submit" className={button} disabled={!reason.trim() || prefix.length + reason.trim().length > 2000 || report.isPending}>
              {report.isPending ? '제출 중…' : '제보 제출'}
            </button>
            <button type="button" className={button} disabled={report.isPending} onClick={() => { closeTarget(); setOpen(false); }}>취소</button>
          </div>
          {report.isError && <p role="alert" className="text-sm text-red-700">제보를 접수하지 못했어요. 다시 시도해 주세요.</p>}
        </form>
      )}
      {report.data && <p role="status" className="text-sm">제보가 접수됐어요.{' '}
        <Link className="underline" href={`/mypage/place-reports/?id=${report.data.id}`}>제보 상태 보기</Link>
      </p>}
    </div>
  );
}
