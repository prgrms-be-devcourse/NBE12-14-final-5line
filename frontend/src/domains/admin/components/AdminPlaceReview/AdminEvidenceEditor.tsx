import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { updateAdminFact, updateAdminPrice, type AdminEvidence } from '../../api/adminApi';
import { placeField, placeFieldLabel, placeSecondaryButton } from '../adminPlaceStyles';
const fieldNames:Record<string,string>={operatingHours:'이용 시간',restDays:'휴무일',openingDate:'개장일',closingDate:'폐장일',openingPeriod:'개장 기간',parking:'주차장',toilet:'화장실',amenities:'편의시설',restrictions:'이용 제한',contactPhone:'전화번호',usageRestrictions:'이용 제한'};
export default function AdminEvidenceEditor({placeId,fact,price}:{placeId:number;fact?:AdminEvidence['facts'][number];price?:AdminEvidence['prices'][number]}) {
  const record=fact??price!;
  const client=useQueryClient();
  const [open,setOpen]=useState(false);
  let initial=fact?.valueJson??'';let structured=false;
  if(fact){try{const parsed=JSON.parse(initial);structured=typeof parsed!=='string';if(!structured)initial=parsed;}catch{structured=true;}}
  const [value,setValue]=useState(initial);
  const [source,setSource]=useState(record.sourceUrl??'');
  const [kind,setKind]=useState(record.sourceKind);
  const [checked,setChecked]=useState(record.checkedAt?.slice(0,16)??'');
  const [from,setFrom]=useState(record.validFrom??'');const [until,setUntil]=useState(record.validUntil??'');
  const [ticket,setTicket]=useState(price?.ticketName??'');const [amount,setAmount]=useState(price?.amountKrw?.toString()??'');
  const [free,setFree]=useState(price?.freeOfCharge??false);
  const [message,setMessage]=useState('');
  const save=useMutation({mutationFn:async()=>{
    const common={sourceUrl:source,sourceKind:kind,checkedAt:checked,validFrom:from||null,validUntil:until||null};
    if(fact){if(structured)JSON.parse(value);await updateAdminFact(placeId,fact.id,{...common,fieldKey:fact.fieldKey,valueJson:structured?value:JSON.stringify(value)});}
    else await updateAdminPrice(placeId,price!.id,{...common,ticketName:ticket||null,amountKrw:free?0:Number(amount),freeOfCharge:free});
  },onSuccess:async()=>{setOpen(false);setMessage('수정한 정보를 검수 대기로 저장했습니다. 검증 후 공개됩니다.');
    await client.invalidateQueries({queryKey:['admin','places','evidence',placeId]});await client.invalidateQueries({queryKey:['places']});
  }});
  return <div className="mt-3"><button type="button" className={placeSecondaryButton} onClick={()=>{setOpen(!open);setMessage('');}}>{open?'수정 취소':'내용 수정'}</button>
    {message&&<p role="status" className="mt-2 text-sm text-emerald-700">{message}</p>}
    {open&&<form className="mt-3 grid gap-3 sm:grid-cols-2" onSubmit={e=>{e.preventDefault();save.mutate();}}>
      {fact?<label className={`${placeFieldLabel} sm:col-span-2`}>{fieldNames[fact.fieldKey]??fact.fieldKey}{structured?' (구조화된 값)':''}<textarea className={placeField} rows={4} required value={value} onChange={e=>setValue(e.target.value)}/></label>:<>
        <label className={placeFieldLabel}>이용권 이름<input className={placeField} maxLength={160} value={ticket} onChange={e=>setTicket(e.target.value)}/></label>
        <label className={placeFieldLabel}>금액(원)<input type="number" min={0} step={1} required disabled={free} className={placeField} value={free?'0':amount} onChange={e=>setAmount(e.target.value)}/></label>
        <label className="flex items-center gap-2 text-sm"><input type="checkbox" checked={free} onChange={e=>setFree(e.target.checked)}/>공식 무료 요금</label></>}
      <label className={placeFieldLabel}>출처 종류<select className={placeField} value={kind} onChange={e=>setKind(e.target.value)}><option value="OFFICIAL_WEBSITE">공식 홈페이지</option><option value="OFFICIAL_PUBLIC_DATA">공공데이터</option><option value="OFFICIAL_TOURISM_ARTICLE">관광공사</option><option value="TOUR_API">TourAPI</option></select></label>
      <label className={placeFieldLabel}>출처 URL<input className={placeField} type="url" required value={source} onChange={e=>setSource(e.target.value)}/></label>
      <label className={placeFieldLabel}>확인 시각<input className={placeField} type="datetime-local" required value={checked} onChange={e=>setChecked(e.target.value)}/></label>
      <label className={placeFieldLabel}>적용 시작<input className={placeField} type="date" value={from} onChange={e=>setFrom(e.target.value)}/></label>
      <label className={placeFieldLabel}>적용 종료<input className={placeField} type="date" min={from||undefined} value={until} onChange={e=>setUntil(e.target.value)}/></label>
      <button type="submit" className={placeSecondaryButton} disabled={save.isPending}>수정 저장</button>
      {save.isError&&<p role="alert" className="text-sm text-red-700">저장하지 못했습니다. 값·출처·기간을 확인하세요.</p>}
    </form>}
  </div>;
}
