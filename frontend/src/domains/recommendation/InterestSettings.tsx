'use client';
import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, Footprints, Umbrella, Waves, Flag, Mountain, Snowflake } from 'lucide-react';
import ActionToast from '@/shared/components/ActionToast';
import { currentMemberQuery } from '@/domains/member/queries/currentMemberQuery';
import { getInterests, saveInterests } from './api';
const icons:Record<string,typeof Footprints>={'아이스스케이팅':Footprints,'해수욕장':Umbrella,'워터파크':Waves,'루지·레일바이크·중력 레이싱':Flag,'스키':Mountain,'눈썰매':Snowflake};
export default function InterestSettings(){
  const client=useQueryClient();const member=useQuery(currentMemberQuery);const interests=useQuery({queryKey:['member-interests',member.data?.id],queryFn:getInterests,enabled:!!member.data});
  const [draft,setDraft]=useState<number[]|null>(null);const [notice,setNotice]=useState(false);
  const selected=draft??interests.data?.categoryIds??[];
  const saved = interests.data?.categoryIds ?? [];
  const changed = selected.length !== saved.length || selected.some(id => !saved.includes(id));
  const save=useMutation({mutationFn:saveInterests,onSuccess:async data=>{client.setQueryData(['member-interests',member.data?.id],data);setDraft(null);setNotice(true);await client.invalidateQueries({queryKey:['recommendations']});}});
  return <section className="max-w-3xl rounded-2xl border border-slate-200 bg-white p-5 sm:p-7"><h1 className="text-xl font-bold">관심 종목</h1><p className="mt-2 text-sm text-slate-500">좋아하는 활동을 선택하면 홈에서 맞춤 장소를 추천해 드립니다.</p>
    {member.data===null&&<p className="mt-5 text-sm">로그인 후 관심 종목을 설정할 수 있습니다.</p>}
    {member.data&&interests.isPending&&<p role="status" className="mt-6 text-sm">관심 종목을 불러오고 있습니다.</p>}
    {interests.isError&&<p role="alert" className="mt-6 text-sm text-red-700">{interests.error.message} <button className="underline" onClick={()=>void interests.refetch()}>다시 시도</button></p>}
    {interests.data&&<><div className="mt-6 grid grid-cols-2 gap-3 sm:grid-cols-3" role="group" aria-label="관심 종목 선택">{interests.data.availableCategories.map(category=>{const Icon=icons[category.name]??Flag;const active=selected.includes(category.id);return <button type="button" key={category.id} disabled={save.isPending} aria-pressed={active} onClick={()=>setDraft(active?selected.filter(id=>id!==category.id):[...selected,category.id])} className={`relative flex min-h-24 flex-col items-center justify-center gap-3 rounded-xl border p-4 text-sm font-medium ${active?'border-[#5942FF] bg-[#F3F0FF] text-[#5942FF]':'border-slate-200 text-slate-600'}`}><Icon size={24} aria-hidden="true"/>{category.name}{active&&<Check size={15} className="absolute top-2 right-2" aria-hidden="true"/>}</button>;})}</div><div className="mt-5 flex items-center justify-between gap-3"><button type="button" disabled={save.isPending} className="text-sm text-slate-500 underline" onClick={()=>setDraft([])}>선택 해제</button><button disabled={save.isPending||!changed} onClick={()=>save.mutate(selected)} className="rounded-lg bg-[#5942FF] px-5 py-3 text-sm font-semibold text-white disabled:opacity-40">{save.isPending?'저장 중…':'관심 종목 저장'}</button></div></>}
    {save.isError&&<p role="alert" className="mt-4 text-sm text-red-700">{save.error.message}</p>}
    {notice&&<ActionToast message="관심 종목을 저장했습니다." onDismiss={()=>setNotice(false)}/>}
  </section>;
}
