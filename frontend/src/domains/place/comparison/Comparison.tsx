'use client';
import { LocateFixed, MapPinOff } from 'lucide-react';
import ShareComparisonButton from './ShareComparisonButton';
import {useState} from 'react';
import Link from 'next/link';
import {useSearchParams} from 'next/navigation';
import {useQueries} from '@tanstack/react-query';
import {apiClient} from '@/shared/lib/http/apiClient';
import {getPlaceDetail,seasonLabel} from '../api/placeApi';
import {placeQueryKeys} from '../queries/placeQueryKeys';
import {compactPlaceAddress} from '../lib/placeCardDisplay';
import {parseIds,normalizeSport,sports} from './selection';
import type {VerifiedPlacePrice} from '../types/placeApi.type';
import KakaoDirectionsButton from '@/app/(service)/_components/PlaceExplorer/KakaoDirectionsButton';
import {readOperatingSchedule} from '@/app/(service)/places/detail/_components/OperatingScheduleTable';
import {findResortGuide} from '@/app/(service)/places/slopes/resortGuides';

const dateToday=()=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Seoul'}).format(new Date());
function fareKey(p:VerifiedPlacePrice){
  const {amountKrw,freeOfCharge,sourceUrl,verifiedAt,rawPriceText,validFrom,validUntil,...conditions}=p;
  void [amountKrw,freeOfCharge,sourceUrl,verifiedAt,validFrom,validUntil];
  return JSON.stringify([conditions,rawPriceText]);
}
export default function Comparison(){
  const params=useSearchParams(),sport=params.get('sport')??'';
  const ids=sports.includes(sport)?parseIds(params.get('ids')):[];
  const [date,setDate]=useState(/^\d{4}-\d{2}-\d{2}$/.test(params.get('date')??'')?params.get('date')!:dateToday);
  const [diff,setDiff]=useState(false),[filter,setFilter]=useState(params.get('ticket')??'');
  const [locationState, setLocationState] = useState<'idle' | 'loading' | 'denied' | 'unavailable'>('idle');
  const [origin,setOrigin]=useState<GeolocationCoordinates>();
  const details=useQueries({queries:ids.map(id=>({queryKey:placeQueryKeys.detail(id),queryFn:({signal}:{signal:AbortSignal})=>getPlaceDetail(id,signal),retry:false}))});
  const places=details.flatMap((q,i)=>q.isSuccess&&q.data.id===ids[i]&&q.data.activities.some(a=>normalizeSport(a.activityTypeName)===sport)?[q.data]:[]);
  const prices=useQueries({queries:places.map(p=>({queryKey:['place-verified-prices',p.id,date],enabled:!!date&&sport!=='해수욕장'&&p.verifiedDetails?.priceDate!==date,queryFn:async({signal}:{signal:AbortSignal})=>(await apiClient.get<{prices:VerifiedPlacePrice[]}>('/api/v1/places/'+p.id+'/verified-details',{params:{visitDate:date},signal})).data.prices}))});
  function locate() {
    if (!navigator.geolocation) {
      setLocationState('unavailable');
      return;
    }
    setLocationState('loading');
    navigator.geolocation.getCurrentPosition(
      position => {
        setOrigin(position.coords);
        setLocationState('idle');
      },
      error => setLocationState(error.code === error.PERMISSION_DENIED ? 'denied' : 'unavailable'),
      { timeout: 8000, maximumAge: 60000 }
    );
  }
  const rows:{label:string;cells:(string|null|undefined)[];best?:string}[]=[];
  const add=(label:string,cells:(string|null|undefined)[],best?:string)=>{if(cells.some(Boolean)&&(!diff||new Set(cells).size>1))rows.push({label,cells,best})};
  add('지역',places.map(p=>compactPlaceAddress(p.address)??p.address));
  if(origin)add('직선거리',places.map(p=>{if(p.latitude==null||p.longitude==null)return null;const rad=Math.PI/180,a=Math.sin((p.latitude-origin.latitude)*rad/2)**2+Math.cos(origin.latitude*rad)*Math.cos(p.latitude*rad)*Math.sin((p.longitude-origin.longitude)*rad/2)**2;return (12742*Math.asin(Math.sqrt(Math.min(1,a)))).toFixed(1)+' km'}));
  add('운영 시즌',places.map(p=>p.activities.filter(a=>normalizeSport(a.activityTypeName)===sport).flatMap(a=>a.seasons.map(seasonLabel)).join(' · ')));
  add('개장 기간',places.map(p=>p.operatingInfo?.openingPeriod));
  const schedules=places.map(p=>{
    const raw=p.operatingInfo?.operatingHours;
    const parts=new Map<string,string>();
    if(!raw)return parts;
    const schedule=readOperatingSchedule(raw);
    if(!schedule){parts.set('운영시간',raw);return parts}
    schedule.columns.forEach((column,index)=>{
      parts.set(column.label+' 운영시간',column.hours);
      if(schedule.preparation[index])parts.set(column.label+' 준비시간',schedule.preparation[index]);
    });
    for(const column of schedule.columns){
      column.departures.forEach((time,index)=>parts.set(column.label+' '+(index+1)+'회차',time));
    }
    if(schedule.remainder)parts.set('운영 안내',schedule.remainder);
    return parts;
  });
  for(const key of new Set(schedules.flatMap(schedule=>[...schedule.keys()])))add(key,schedules.map(schedule=>schedule.get(key)));
  add('휴무일',places.map(p=>p.operatingInfo?.restDays));
  if(sport==='스키')add('슬로프',places.map(p=>findResortGuide(p.homepage,p.name)?.slopes.map(s=>[s.name,s.difficulty].filter(Boolean).join(' · ')).join('\n')));
  // The research endpoint only contains NEEDS_REVIEW evidence. Public comparison
  // uses the verified fields already present on the published detail response.
  const factLabels: Record<string,string> = {
    parking:'주차', facilities:'편의시설', resurfacingTimes:'정빙 시간', freeSkatingHours:'자유 이용시간',
    departures:'출발 회차', restriction:'이용 제한', restrictions:'이용 제한 조건',
    attractions:'어트랙션', indoorHours:'실내 운영시간', outdoorHours:'실외 운영시간',
  };
  for (const [field, label] of Object.entries(factLabels)) {
    add(label, places.map(p => {
      const value = p.verifiedDetails?.activityDetails[field] ?? p.verifiedDetails?.operating[field];
      return typeof value === 'string' ? value : undefined;
    }));
  }
  const fares=places.map((place,i)=>{
    if (!date || sport==='해수욕장') return [];
    const embedded=place.verifiedDetails;
    const values=embedded?.priceDate===date ? embedded.prices : prices[i]?.data;
    return (values??[]).filter(p=>(p.amountKrw!==null&&p.amountKrw>0)||p.freeOfCharge);
  });
  const groups=new Map(fares.flat().map(p=>[fareKey(p),p]));
  const labelOf=(p:VerifiedPlacePrice)=>[p.ticketName||p.priceKind,p.ageBand,p.dayType,p.durationMinutes&&p.durationMinutes+'분',p.useCount&&p.useCount+'회',p.passengerCount&&p.passengerCount+'인승',({PERSON:'1인당',VEHICLE:'차량 1대당',EQUIPMENT:'장비당',GROUP:'그룹당'} as Record<string,string>)[p.priceUnit??''],p.seasonLabel,p.equipmentType,p.residencyCondition,typeof p.additionalConditions==='string'&&p.additionalConditions].filter(Boolean).join(' · ');
  for(const [key,p] of groups){
    const label=labelOf(p);if(filter&&filter!==label)continue;
    const amounts=fares.map(items=>{const matches=new Set(items.filter(x=>fareKey(x)===key).map(x=>x.freeOfCharge?0:x.amountKrw));return matches.size===1?[...matches][0]:null});
    const money=(n:number)=>n===0?'무료':n.toLocaleString('ko-KR')+'원';
    const known=amounts.filter((n):n is number=>n!=null);
    add(label,amounts.map(n=>n==null?null:money(n)),known.length>=2&&new Set(known).size>1&&p.priceUnit&&p.ticketName&&p.ageBand&&!p.rawPriceText?money(Math.min(...known)):undefined)
  }
  return <main className="mx-auto w-full max-w-6xl px-4 py-8"><Link href="/explore/">← 장소 탐색</Link><h1 className="my-5 text-3xl font-bold">{sport} 장소 비교</h1>{!ids.length?<p>같은 종목의 장소 2~3곳을 선택하세요.</p>:details.some(q=>q.isPending)?<p role="status">장소를 불러오는 중입니다.</p>:places.length<2?<p>비교 가능한 공개 장소가 두 곳 이상 필요합니다.</p>:<>
    {places.length!==ids.length&&<p>공개 상태와 종목이 일치하는 장소만 표시합니다.</p>}
    <div className="mb-5 flex flex-wrap items-center gap-x-5 gap-y-3 rounded-xl bg-slate-50 p-4 text-sm [&_button]:rounded-lg [&_button]:border [&_button]:border-slate-200 [&_button]:bg-white [&_button]:px-3 [&_button]:py-2 [&_label]:flex [&_label]:items-center [&_label]:gap-2 [&_select]:rounded [&_select]:bg-white [&_select]:p-2"><label>방문일 <input type="date" value={date} onChange={e=>setDate(e.target.value)}/></label><label>이용 조건 <select className="max-w-48" value={filter} onChange={e=>setFilter(e.target.value)}><option value="">전체 요금제</option>{[...new Set([...groups.values()].map(labelOf))].map(l=><option key={l}>{l}</option>)}</select></label><label><input type="checkbox" checked={diff} onChange={e=>setDiff(e.target.checked)}/> 차이만 보기</label><ShareComparisonButton date={date} ticket={filter}/><div className="flex flex-wrap items-center gap-2">
      <button type="button" onClick={locate} disabled={locationState === 'loading'}
        className="inline-flex items-center gap-1.5 font-medium disabled:opacity-60">
        <LocateFixed size={15} aria-hidden="true" />
        {locationState === 'loading' ? '위치 확인 중' : origin ? '거리 다시 계산' : '내 위치에서 거리'}
      </button>
      <span role="status">
        {locationState === 'denied' && <span className="inline-flex items-center gap-1 rounded-md bg-amber-50 px-2 py-1 text-xs font-medium text-amber-900">
          <MapPinOff size={13} aria-hidden="true" /> 브라우저에서 위치를 허용해 주세요
        </span>}
        {locationState === 'unavailable' && <span className="text-xs text-slate-600">현재 위치를 가져오지 못했어요</span>}
      </span>
    </div></div>
    {(prices.some(x=>x.isEnabled && x.isError))&&<p role="alert">일부 이용 정보를 불러오지 못했습니다.</p>}
    <div className="overflow-x-auto"><table style={{minWidth:130+places.length*210}} className="w-full table-fixed border-collapse text-left text-sm leading-6"><caption className="sr-only">장소별 방문 정보 및 이용 조건 비교</caption><thead><tr><th className="sticky left-0 w-32 bg-slate-50 p-3">비교 항목</th>{places.map(p=><th key={p.id} className="min-w-44 bg-slate-50 p-3 align-top"><div className="flex items-start justify-between gap-3">
      <Link className="min-w-0 break-keep py-1 text-[#5147ff] underline-offset-4 hover:underline [overflow-wrap:anywhere]" href={'/places/detail/?id='+p.id}>{p.name}</Link>
      <KakaoDirectionsButton place={p}/>
    </div></th>)}</tr></thead><tbody>{rows.map((r,i)=><tr key={i} className="border-b border-slate-200"><th scope="row" className="sticky left-0 max-w-52 min-w-24 bg-white p-3">{r.label}</th>{r.cells.map((c,j)=><td key={j} className={'whitespace-pre-line p-3 align-top tabular-nums '+(r.best&&r.best===c?'font-bold text-[#5147ff]':'')}>{c||'—'}{r.best&&r.best===c?' · 최저가':''}</td>)}</tr>)}</tbody></table></div></>}</main>
}
