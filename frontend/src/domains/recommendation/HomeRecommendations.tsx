'use client';
import Link from 'next/link';
import KakaoDirectionsButton from '@/app/(service)/_components/PlaceExplorer/KakaoDirectionsButton';
import { useState, useSyncExternalStore } from 'react';
import { useQuery } from '@tanstack/react-query';
import { currentMemberQuery } from '@/domains/member/queries/currentMemberQuery';
import PlaceCardBody from '@/domains/place/components/PlaceCardBody';
import FavoritePlaceButton from '@/app/(service)/places/detail/_components/FavoritePlaceButton';
import { getInterests, getRecommendations } from './api';
const subscribeToHydration = () => () => {};
export default function HomeRecommendations(){
  const hydrated = useSyncExternalStore(subscribeToHydration, () => true, () => false);
  if (!hydrated) return <section aria-label="추천 장소 로딩" className="border-t border-slate-200 py-5 sm:py-7"><div className="h-7 w-56 rounded bg-slate-100" /></section>;
  return <HydratedRecommendations />;
}
function HydratedRecommendations(){
  const [expanded,setExpanded]=useState(false);
  const member=useQuery(currentMemberQuery);
  const interests=useQuery({queryKey:['member-interests',member.data?.id],queryFn:getInterests,enabled:!!member.data});
  const [categoryId,setCategory]=useState<number|undefined>();const [position,setPosition]=useState<{latitude:number;longitude:number}>();const [locationMessage,setLocationMessage]=useState('');
  const effectiveCategory=categoryId&&interests.data?.categoryIds.includes(categoryId)?categoryId:undefined;
  const recommendations=useQuery({queryKey:['recommendations',member.data?.id??null,interests.data?.categoryIds,effectiveCategory,position],queryFn:({signal})=>getRecommendations({...position,categoryId:effectiveCategory,limit:9},signal),enabled:!member.isPending&&(!member.data||interests.isSuccess)});
  function locate(){
    if(!navigator.geolocation){setLocationMessage('위치 기능을 사용할 수 없어 거리 없이 추천합니다.');return;}
    setLocationMessage('현재 위치를 확인하고 있습니다.');
    navigator.geolocation.getCurrentPosition(p=>{setPosition({latitude:p.coords.latitude,longitude:p.coords.longitude});setLocationMessage('현재 위치를 반영했습니다.');},()=>{setPosition(undefined);setLocationMessage('위치를 사용하지 않고 추천합니다.');},{timeout:10000,maximumAge:60000});
  }
  return <section className="border-t border-slate-200 py-5 sm:py-7" aria-labelledby="recommendation-heading"><div className="flex flex-wrap items-start justify-between gap-4"><div><h2 id="recommendation-heading" className="text-xl font-bold sm:text-2xl">{recommendations.data?.personalized?'회원님을 위한 맞춤 추천':'새롭게 발견하는 액티비티'}</h2><p className="mt-2 text-sm text-slate-500">{recommendations.data?.hasInterests?'관심 종목과 거리, 시즌, 이용 기록을 함께 살펴보세요.':'관심 종목을 선택하면 취향에 맞는 장소를 추천해 드립니다.'}</p></div><Link href={member.data?'/mypage/interests/':'/login/?next=%2Fmypage%2Finterests%2F'} className="text-sm font-medium text-[#5942FF]">{member.data?'관심 종목 설정':'로그인하고 관심 종목 설정'} ↗</Link></div>
    <div className="mt-5 flex flex-wrap items-center gap-2"><button aria-pressed={!categoryId} className="rounded-full border border-slate-200 px-3 py-2 text-xs" onClick={()=>setCategory(undefined)}>전체</button>{interests.data?.availableCategories.filter(c=>interests.data.categoryIds.includes(c.id)).map(c=><button key={c.id} aria-pressed={categoryId===c.id} onClick={()=>setCategory(c.id)} className={`rounded-full border px-3 py-2 text-xs ${categoryId===c.id?'border-[#5942FF] bg-[#F3F0FF] text-[#5942FF]':'border-slate-200'}`}>{c.name}</button>)}<button className="ml-auto text-xs text-[#5942FF] underline" onClick={locate}>내 위치로 추천</button>{position&&<button className="text-xs text-slate-500 underline" onClick={()=>{setPosition(undefined);setLocationMessage('거리 없이 추천합니다.');}}>위치 사용 해제</button>}</div>
    {locationMessage&&<p role="status" className="mt-2 text-xs text-slate-500">{locationMessage}</p>}
    {(member.isPending||recommendations.isPending)&&!interests.isError&&<div role="status" className="mt-3 grid grid-cols-1 gap-4 sm:grid-cols-3">{[0,1,2].map(i=><div key={i} className="aspect-[4/3] rounded-xl bg-slate-100 motion-safe:animate-pulse"/>)}<span className="sr-only">추천 장소를 불러오고 있습니다.</span></div>}
    {(recommendations.isError||interests.isError)&&<div role="alert" className="mt-6 text-sm text-red-700">추천을 불러오지 못했습니다. <button className="underline" onClick={()=>{void recommendations.refetch();if(interests.isError)void interests.refetch();}}>다시 시도</button></div>}
    {recommendations.data?.items.length===0&&<p className="mt-7 rounded-xl bg-slate-50 p-8 text-center text-sm text-slate-500">조건에 맞는 공개 장소가 없습니다. 다른 종목도 살펴보세요.</p>}
    <ul id="recommended-places" className="mt-3 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">{recommendations.data?.items.slice(0, expanded ? undefined : 3).map(place=><li key={place.id} className="relative min-w-0"><div className="absolute top-3 right-3 z-10 flex items-center gap-2"><KakaoDirectionsButton place={place}/><FavoritePlaceButton placeId={place.id} placeName={place.name??'장소'} iconOnly/></div><Link href={`/places/detail/?id=${place.id}`} aria-label={`${place.name} 상세 보기`}><PlaceCardBody place={place} category={place.category}/></Link><div className="mt-3 flex flex-wrap gap-1.5">{place.recommendationType==='POPULAR_FALLBACK'&&<span className="rounded-md bg-slate-100 px-2 py-1 text-[11px] text-slate-600">다른 종목도 둘러보기</span>}{place.reasons.slice(0,expanded ? undefined : 1).map(reason=><span key={reason} className="text-xs leading-5 text-slate-600">{reason}</span>)}</div></li>)}</ul>
    {(recommendations.data?.items.length ?? 0)>3 && <button type="button" aria-expanded={expanded} aria-controls="recommended-places" onClick={()=>setExpanded(!expanded)} className="mt-4 min-h-11 rounded-lg border border-slate-200 px-5 text-sm font-semibold">{expanded ? '추천 접기' : '추천 전체 보기'}</button>}
  </section>;
}
