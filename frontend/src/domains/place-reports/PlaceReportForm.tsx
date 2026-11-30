'use client';
import Link from 'next/link';
import { useState } from 'react';
import { Flag, X } from 'lucide-react';
import { ApiError } from '@/shared/lib/http/apiError';
import { reportCategories, submitPlaceReport } from './api';
export default function PlaceReportForm({placeId}:{placeId:number}) {
  const [open,setOpen]=useState(false);
  const [category,setCategory]=useState<keyof typeof reportCategories>('HOURS');
  const [description,setDescription]=useState('');
  const [source,setSource]=useState('');
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState('');
  const [success,setSuccess]=useState(false);
  const [login,setLogin]=useState(false);
  return <section className="my-6 rounded-2xl border border-[#e5e3ef] bg-white p-5" aria-label="장소 정보 오류 제보">
    <div className="flex items-center justify-between gap-3"><div><h2 className="text-base font-semibold text-[#182238]">정보가 다른가요?</h2><p className="mt-1 text-sm text-slate-500">변경된 내용을 알려주시면 운영자가 확인합니다.</p></div><button type="button" aria-expanded={open} className="flex shrink-0 items-center gap-2 rounded-lg bg-[#F3F0FF] px-3 py-2 text-sm font-medium text-[#5942FF]" onClick={()=>setOpen(!open)}>{open?<X size={16}/>:<Flag size={16}/>} {open?'닫기':'오류 제보'}</button></div>
    {success&&<p role="status" className="mt-4 text-sm text-[#5942FF]">제보가 접수됐습니다. <Link className="underline" href="/mypage/place-reports/">내 제보 상태 보기</Link></p>}
    {open&&<form className="mt-5 grid gap-4" onSubmit={async event=>{
      event.preventDefault();if(busy)return;setBusy(true);setError('');setLogin(false);
      try {await submitPlaceReport(placeId,category,description.trim(),source.trim());setSuccess(true);setOpen(false);setDescription('');setSource('');}
      catch(cause){setError(cause instanceof Error?cause.message:'제보하지 못했습니다. 다시 시도해 주세요.');setLogin(cause instanceof ApiError&&cause.details.kind==='http'&&cause.details.status===401);}
      finally{setBusy(false);}
    }}>
      <label className="grid gap-2 text-sm font-medium">수정할 항목<select className="rounded-lg border border-slate-200 p-3" value={category} onChange={event=>setCategory(event.target.value as keyof typeof reportCategories)}>{Object.entries(reportCategories).map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label>
      <label className="grid gap-2 text-sm font-medium">제보 내용<textarea required maxLength={2000} rows={4} className="resize-y rounded-lg border border-slate-200 p-3 font-normal" placeholder="현재 안내와 다른 내용, 확인한 날짜 등을 알려주세요. 개인정보는 적지 마세요." value={description} onChange={event=>setDescription(event.target.value)}/><span className="text-right text-xs font-normal text-slate-500">{description.length}/2,000</span></label>
      <label className="grid gap-2 text-sm font-medium">참고 링크 <span className="text-xs font-normal text-slate-500">선택</span><input type="url" maxLength={1000} placeholder="https://" className="rounded-lg border border-slate-200 p-3 font-normal" value={source} onChange={event=>setSource(event.target.value)}/></label>
      {error&&<p role="alert" className="text-sm text-red-700">{error} {login&&<Link className="underline" href={`/login/?returnTo=${encodeURIComponent(`/places/detail/?id=${placeId}`)}`}>로그인하기</Link>}</p>}
      <div className="flex justify-end"><button disabled={busy||!description.trim()} className="rounded-lg bg-[#5942FF] px-5 py-3 text-sm font-semibold text-white disabled:opacity-50">{busy?'접수 중…':'제보 보내기'}</button></div>
    </form>}
  </section>;
}
