import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { getAdminRegions, updateClassification } from '../../api/adminApi';
import type { AdminPlaceDetail } from '../../types/adminPlace.type';
import { placeField, placeSecondaryButton } from '../adminPlaceStyles';

export default function AdminClassification({place}:{place:AdminPlaceDetail}) {
  const client=useQueryClient();
  const regions=useQuery({queryKey:['admin','regions'],queryFn:getAdminRegions});
  const [regionId,setRegion]=useState(place.regionId);
  const [activities,setActivities]=useState(place.activities);
  const [saved,setSaved]=useState(false);
  const save=useMutation({mutationFn:()=>updateClassification(place.id,{regionId,activities}),onSuccess:async()=>{
    setSaved(true);await client.invalidateQueries({queryKey:['admin','places','detail',place.id]});
    await client.invalidateQueries({queryKey:['places']});await client.invalidateQueries({queryKey:['recommendations']});
  }});
  const seasons=[['SPRING','봄'],['SUMMER','여름'],['AUTUMN','가을'],['WINTER','겨울']];
  return <section aria-label="지역·시즌·실내외 분류" className="space-y-4 rounded-xl border border-slate-200 p-4">
    <h4 className="font-bold">지역·시즌·실내외 분류</h4>
    <label className="block text-sm">지역<select className={placeField} value={regionId} onChange={e=>{setRegion(Number(e.target.value));setSaved(false);}}>
      {!regions.data?.some(r=>r.id===regionId)&&<option value={regionId}>{place.regionName}</option>}
      {regions.data?.map(r=><option key={r.id} value={r.id}>{r.name}</option>)}</select></label>
    {regions.isError&&<p role="alert" className="text-sm text-red-700">지역 목록을 불러오지 못했습니다. <button onClick={()=>void regions.refetch()}>다시 시도</button></p>}
    {activities.length===0&&<p className="text-sm text-slate-500">등록된 종목이 없어요.</p>}
    {activities.map((a,index)=><fieldset key={a.placeActivityId} className="space-y-2 rounded-lg bg-slate-50 p-3"><legend className="px-1 text-sm font-semibold">{a.activityTypeName}</legend>
      <label className="block text-sm">실내외<select aria-label={`${a.activityTypeName} 실내외`} className={placeField} value={a.environmentType??''} onChange={e=>{setSaved(false);setActivities(items=>items.map((item,i)=>i===index?{...item,environmentType:e.target.value||null}:item));}}>
        <option value="">미분류</option><option value="INDOOR">실내</option><option value="OUTDOOR">실외</option><option value="BOTH">실내·실외</option></select></label>
      <div className="flex flex-wrap gap-4">{seasons.map(([value,label])=><label key={value} className="flex items-center gap-2 text-sm"><input type="checkbox" checked={a.seasons.includes(value)} onChange={e=>{setSaved(false);setActivities(items=>items.map((item,i)=>i===index?{...item,seasons:e.target.checked?[...item.seasons,value]:item.seasons.filter(s=>s!==value)}:item));}}/>{label}</label>)}</div>
    </fieldset>)}
    <p className="text-xs text-slate-500">계절은 활동 탐색용 분류이며 당일 영업 여부를 의미하지 않습니다. 확인한 항목만 선택하세요.</p>
    <button className={placeSecondaryButton} disabled={save.isPending} onClick={()=>save.mutate()}>{save.isPending?'저장 중…':'분류 저장'}</button>
    {saved&&<p role="status" className="text-sm text-emerald-700">분류를 저장했습니다.</p>}{save.isError&&<p role="alert" className="text-sm text-red-700">분류를 저장하지 못했습니다.</p>}
  </section>;
}
