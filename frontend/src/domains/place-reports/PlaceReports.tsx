'use client';
import Link from 'next/link';
import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import AdminPlaceDetail from '@/domains/admin/components/AdminPlaceReview/AdminPlaceDetail';
import { loadPlaceReports, processPlaceReport, reportCategories, reportStatuses, type ReportStatus, type PlaceReport } from './api';
const button='rounded-lg border border-slate-200 px-3 py-2 text-sm disabled:opacity-40';
function ReportItem({report,admin,busy,onProcess,onEdit}:{report:PlaceReport;admin:boolean;busy:boolean;onProcess:(status:ReportStatus,memo:string)=>void;onEdit:()=>void}) {
  const [memo,setMemo]=useState('');
  const safeSource=report.sourceUrl&&/^https?:\/\//i.test(report.sourceUrl)?report.sourceUrl:null;
  return <li className="rounded-2xl border border-slate-200 bg-white p-5">
    <div className="flex flex-wrap items-center justify-between gap-2"><span className="rounded-lg bg-[#F3F0FF] px-3 py-1 text-xs font-semibold text-[#5942FF]">{reportStatuses[report.status]}</span><time className="text-xs text-slate-500">{String(report.createdAt).slice(0,16).replace('T',' ')}</time></div>
    <Link href={`/places/detail/?id=${report.placeId}`} className="mt-3 block text-lg font-semibold text-[#182238]">{report.placeName} ↗</Link>
    <p className="mt-1 text-xs font-medium text-slate-500">{reportCategories[report.category]} · 제보 #{report.id}</p>
    <p className="mt-4 whitespace-pre-wrap break-words text-sm leading-7">{report.description}</p>
    {safeSource&&<a href={safeSource} target="_blank" rel="noopener noreferrer" className="mt-3 inline-block break-all text-sm text-[#5942FF] underline">참고 링크 ↗</a>}
    {report.responseMemo&&<div className="mt-4 rounded-lg bg-slate-50 p-4"><h3 className="text-sm font-semibold">운영자 답변</h3><p className="mt-2 whitespace-pre-wrap break-words text-sm leading-6">{report.responseMemo}</p></div>}
    {admin&&<button type="button" className={`${button} mt-4`} onClick={onEdit}>장소 정보 수정</button>}
    {admin&&['PENDING','IN_REVIEW'].includes(report.status)&&<div className="mt-4 border-t border-slate-100 pt-4">
      <label className="grid gap-2 text-sm">처리 답변<textarea rows={3} maxLength={1000} className="rounded-lg border border-slate-200 p-3" placeholder="확인한 내용과 처리 결과를 작성해 주세요." value={memo} onChange={event=>setMemo(event.target.value)}/></label>
      <p className="mt-2 text-xs text-slate-500">처리 상태 변경은 장소 정보를 자동으로 수정하지 않습니다.</p>
      <div className="mt-3 flex flex-wrap justify-end gap-2">{report.status==='PENDING'&&<button disabled={busy} className={button} onClick={()=>onProcess('IN_REVIEW',memo)}>검토 시작</button>}<button disabled={busy||!memo.trim()} className={button} onClick={()=>onProcess('REJECTED',memo)}>반려</button><button disabled={busy||!memo.trim()} className="rounded-lg bg-[#5942FF] px-4 py-2 text-sm font-semibold text-white disabled:opacity-40" onClick={()=>onProcess('RESOLVED',memo)}>처리 완료</button></div>
    </div>}
  </li>;
}
export default function PlaceReports({admin=false}:{admin?:boolean}) {
  const [status,setStatus]=useState('PENDING');
  const [page,setPage]=useState(0);
  const [placeId,setPlaceId]=useState<number|null>(null);
  const client=useQueryClient();
  const reports=useQuery({queryKey:['place-reports',admin,status,page],queryFn:()=>loadPlaceReports(admin,status,page)});
  const mutation=useMutation({mutationFn:({id,status,memo}:{id:number;status:ReportStatus;memo:string})=>processPlaceReport(id,status,memo),onSuccess:()=>client.invalidateQueries({queryKey:['place-reports']})});
  if(placeId!==null) return <div><button type="button" className={`${button} mb-5`} onClick={()=>setPlaceId(null)}>← 제보 목록</button><AdminPlaceDetail placeId={placeId}/></div>;
  return <div className="max-w-4xl"><h1 className="text-2xl font-bold text-[#182238]">{admin?'장소 정보 오류 제보':'내 제보 상태'}</h1><p className="mt-2 text-sm text-slate-500">{admin?'제보 내용을 확인하고 장소 정보 수정과 처리 결과를 관리하세요.':'보내주신 제보의 검토 상태와 운영자 답변을 확인하세요.'}</p>
    {admin&&<div className="my-5 flex flex-wrap gap-2" aria-label="제보 상태 필터">{[['','전체'],...Object.entries(reportStatuses)].map(([value,label])=><button type="button" key={value} aria-label={`${label} 제보 필터`} aria-pressed={status===value} className={`${button} ${status===value?'bg-[#F3F0FF] text-[#5942FF]':''}`} onClick={()=>{setStatus(value);setPage(0);mutation.reset();}}>{label}</button>)}</div>}
    {reports.isPending&&<p role="status" className="py-10 text-sm text-slate-500">제보를 불러오고 있습니다.</p>}
    {reports.isError&&<div role="alert" className="my-5 rounded-lg bg-red-50 p-4 text-sm text-red-700"><p>{reports.error.message}</p><button className="mt-2 underline" onClick={()=>void reports.refetch()}>다시 시도</button></div>}
    {mutation.isError&&<p role="alert" className="my-4 text-sm text-red-700">{mutation.error.message}</p>}
    {reports.data&&<><p className="my-4 text-xs text-slate-500">총 {reports.data.total}건</p>{reports.data.items.length===0&&<p className="rounded-xl bg-slate-50 p-8 text-center text-sm text-slate-500">{admin?'해당 상태의 제보가 없습니다.':'아직 보낸 제보가 없습니다.'}</p>}<ul className="space-y-4">{reports.data.items.map(report=><ReportItem key={report.id} report={report} admin={admin} busy={mutation.isPending} onEdit={()=>setPlaceId(report.placeId)} onProcess={(status,memo)=>mutation.mutate({id:report.id,status,memo})}/>)}</ul><nav aria-label="제보 페이지" className="mt-5 flex justify-end gap-3"><button className={button} disabled={page===0} onClick={()=>setPage(page-1)}>이전</button><span className="self-center text-sm">{page+1}</span><button className={button} disabled={(page+1)*reports.data.size>=reports.data.total} onClick={()=>setPage(page+1)}>다음</button></nav></>}
  </div>;
}
