'use client';
import { useQuery } from '@tanstack/react-query';
import Link from 'next/link';
import type { ReactNode } from 'react';
import { getWaterparkFacilities } from '@/domains/place/lib/waterparkFacilities';
import { safeHttpUrl } from '@/domains/place/lib/placeLinks';
import { apiClient } from '@/shared/lib/http/apiClient';
import type { PlaceOperatingInfoData, PlaceRecheckHint, VerifiedPlaceFact } from '@/domains/place/types/placeApi.type';
import CategoryPlaceDetails, { hasResearchPrice, type PlaceEvidence as Evidence } from './CategoryPlaceDetails';
import { filterRecheckReferences, preferVerifiedOperatingEvidence, visibleRecheckHints } from './operatingEvidence';
import PlaceRecheckNotice from './PlaceRecheckNotice';
const officialSkiPrices: Record<string, string> = {
  'alpensia.com': 'https://www.alpensia.com/ski/use-cost-lift.do',
  'jisanresort.co.kr': 'https://www.jisanresort.co.kr/w/ski/use/rental.asp',
  'phoenixhnr.co.kr': 'https://www.phoenixhnr.co.kr/static/pyeongchang/guide/price/snowpark',
  'elysian.co.kr': 'https://elysian.co.kr/about-gangchon/ski',
};

export default function ResearchEvidencePanel({placeId,operatingInfo,verifiedFacts=[],recheckHints=[],activities=[],sourcesOnly=false,verifiedPriceAvailable=false,homepage,placeName,admissionPanel}:{sourcesOnly?:boolean;placeId:number;hideEmpty?:boolean;operatingInfo?:PlaceOperatingInfoData|null;verifiedFacts?:VerifiedPlaceFact[];recheckHints?:PlaceRecheckHint[];activities?:string[];verifiedPriceAvailable?:boolean;homepage?:string|null;placeName?:string|null;admissionPanel?:ReactNode}){
  const evidence=useQuery({queryKey:['place-research-details',placeId],staleTime:60000,queryFn:async()=> (await apiClient.get<Evidence[]>(`/api/v1/places/${placeId}/research-details`)).data});
  const reference:Evidence[]=[...(evidence.data ?? [])];
  const normalize=(value:string)=>value.replace(/<[^>]*>/g,' ').replace(/&nbsp;/g,' ').replace(/[\s·,，:：–—-]+/g,'').trim();
  function add(label:string,text:string|null|undefined){
    if(!text?.trim())return;
    const key=normalize(text);
    if(reference.some(item=>item.label===label && normalize(item.text)===key))return;
    reference.push({label,text,sourceUrl:(operatingInfo?.verificationStatus==='VERIFIED' ? operatingInfo.officialSourceUrl : operatingInfo?.sourceUrl)??'',checkedAt:operatingInfo?.verificationStatus==='VERIFIED' ? operatingInfo.comparedAt??'' : '',status:operatingInfo?.verificationStatus??'UNVERIFIED'});
  }
  if(operatingInfo){
    add('개장 기간',operatingInfo.openingPeriod);
    add('운영시간',operatingInfo.operatingHours);add('휴무일',operatingInfo.restDays);
    add('이용요금 원문',operatingInfo.feeInfo);add('문의전화',operatingInfo.contactPhone);
  }
  const pending = visibleRecheckHints(recheckHints, verifiedFacts);
  const items = preferVerifiedOperatingEvidence(filterRecheckReferences(reference, pending), verifiedFacts);
  if(sourcesOnly) return <EvidenceSources items={items}/>;
  const hasAdmission = activities.some(activity =>
    ['아이스스케이팅', '워터파크', '스키', '눈썰매', '루지', '레일바이크', '중력 레이싱'].includes(activity));
  const ski = activities.includes('스키');
  const waterparkFacilities = activities.includes('워터파크') ? getWaterparkFacilities(placeName ?? null, items) : [];
  const host = homepage ? new URL(homepage).hostname.replace(/^www\./, '') : '';
  const priceGuide = ski
    ? officialSkiPrices[host] ?? (items.some(item => safeHttpUrl(item.sourceUrl)?.startsWith('https://www.alpensia.com/'))
      ? officialSkiPrices['alpensia.com'] : homepage)
    : homepage;
  const hasReferencePrice = hasResearchPrice(items, ski);
  const showPriceGuide = Boolean(priceGuide) && !activities.includes('아이스스케이팅') && hasAdmission && !verifiedPriceAvailable && !hasReferencePrice && !evidence.isPending;
  if (evidence.isSuccess && items.length === 0 && !showPriceGuide && !admissionPanel && waterparkFacilities.length === 0 && !pending.length) return null;
  return <section id="research-evidence" className="my-3 space-y-3" aria-labelledby="research-heading"><h2 id="research-heading" className="text-lg font-bold">방문 정보</h2>
    {evidence.isPending&&<div role="status" aria-label="조사 자료 로딩 중" className="mt-4 space-y-3"><div className="h-4 w-2/3 rounded bg-slate-100"/><div className="h-4 w-1/2 rounded bg-slate-100"/><span className="sr-only">자료를 불러오고 있어요.</span></div>}
    {evidence.isError&&<p role="alert" className="mt-4 text-sm">조사 자료를 불러오지 못했어요. <button className="underline" onClick={()=>void evidence.refetch()}>다시 시도</button></p>}
    <div className="mt-5"><CategoryPlaceDetails activities={activities} items={items} admissionPanel={admissionPanel}/></div>
    <PlaceRecheckNotice hints={pending} />
    {waterparkFacilities.length > 0 && <section aria-labelledby="waterpark-facilities-heading" className="rounded-2xl border border-[#e9edf3] p-5">
      <h3 id="waterpark-facilities-heading" className="text-base font-semibold">물놀이 시설</h3>
      <ul className="mt-3 flex flex-wrap gap-2">{waterparkFacilities.slice(0, 6).map(item =>
        <li key={`${item.environment}:${item.name}`} className="rounded-full bg-[#F3F0FF] px-3 py-1 text-xs text-indigo-700">{item.name}</li>)}</ul>
      <Link href={`/places/attractions/?id=${placeId}`} className="mt-4 inline-block text-sm font-semibold text-indigo-700">시설별 이용 조건 보기 →</Link>
    </section>}
    {activities.includes('워터파크') && !evidence.isPending && !waterparkFacilities.length && homepage && <a href={homepage} target="_blank" rel="noopener noreferrer" className="inline-flex min-h-11 items-center text-sm text-indigo-700 underline">공식 시설 안내 ↗</a>}
    {showPriceGuide && <section className="rounded-2xl border border-[#e9edf3] p-5" aria-labelledby="place-price-guide">
      <h3 id="place-price-guide" className="text-base font-semibold">이용 요금</h3>

      {priceGuide && <a className="mt-3 inline-block text-sm font-semibold text-[#5942FF] underline"
        href={priceGuide} target="_blank" rel="noopener noreferrer">공식 안내에서 요금 보기 ↗</a>}
    </section>}
  </section>;
}

export function EvidenceSources({items}:{items:Evidence[]}) {
  if(!items.length)return null;
  return <details className="mt-4 text-[12px]/6 text-[#637188]">
    <summary className="w-fit cursor-pointer rounded py-2 font-medium text-[#5942FF] focus-visible:outline-2">상세 출처 및 확인 내역</summary>
    <ul className="mt-2 divide-y divide-slate-100">{items.map((item,index)=>{
      const source=safeHttpUrl(item.sourceUrl);
      return <li key={`${item.label}-${index}`} className="py-3">
        <p className="font-semibold text-slate-700">{item.label}</p>
        <p>{item.status==='VERIFIED'?'확인된 안내':'방문 전 현재 적용 여부를 확인해 주세요.'}{item.checkedAt?` · 자료 확인일 ${item.checkedAt.slice(0,10)}`:''}</p>
        {source&&<a href={source} target="_blank" rel="noopener noreferrer" className="break-all underline underline-offset-2">{new URL(source).hostname} · 원문 안내 ↗</a>}
      </li>;
    })}</ul>
  </details>;
}
