'use client';
import HomeRecommendations from '@/domains/recommendation/HomeRecommendations';
import Link from 'next/link';
import { useSearchParams } from 'next/navigation';
import { useQueries } from '@tanstack/react-query';
import { Search, Snowflake, Waves, Umbrella, Flag, Mountain, Footprints, ArrowUpRight } from 'lucide-react';
import { usePlaceCatalog } from '@/domains/place/hooks/usePlaces';
import PhotoFooterLinks from './PhotoFooterLinks';
import { getPlacePhoto } from '@/domains/place/components/PlacePhoto/PlacePhoto';
import type { PlaceSummary } from '@/domains/place/types/placeApi.type';
import { getPlacePage } from '@/domains/place/api/placeApi';
import PlaceExplorer from './PlaceExplorer/PlaceExplorer';
const activities = [ ['아이스스케이팅',Footprints],['해수욕장',Umbrella],['워터파크',Waves],['루지·레일바이크·중력 레이싱',Flag],['스키',Mountain],['눈썰매',Snowflake] ] as const;
const href=(name:string)=>`/explore/?category=${encodeURIComponent(name)}`;
function HeroSection({photo}:{photo:ReturnType<typeof getPlacePhoto>}) { return <section className="relative overflow-hidden rounded-2xl bg-[#211e38] text-white">
  {photo && <img src={photo.url} alt="" fetchPriority="high" className="absolute inset-0 h-full w-full object-contain"/>}
  <div className="relative flex min-h-[200px] md:min-h-[250px] lg:min-h-[300px] flex-col justify-end bg-black/35 px-5 py-5 sm:px-9 sm:py-7">
    <h1 className="max-w-[17ch] text-3xl font-bold leading-tight sm:text-5xl">이번 주말, 밖에서 뭐 하지?</h1>
    <form action="/explore/" className="mt-4 flex max-w-xl items-center gap-2 rounded-xl bg-white p-2 text-[#17172B]"><Search className="ml-2 shrink-0" size={20}/><input aria-label="장소명 또는 키워드" name="query" placeholder="어떤 장소를 찾고 있나요?" className="min-w-0 flex-1 rounded-md p-2 focus-visible:outline-2 focus-visible:outline-indigo-600"/><button className="shrink-0 rounded-lg bg-[#5942FF] px-4 py-3 text-sm font-semibold text-white">탐색하기</button></form></div></section>; }
function Footer(){return <footer className="mt-16 flex flex-wrap justify-between gap-6 border-t border-slate-200 py-9 text-sm text-slate-500"><div><Link href="/" className="text-xl font-bold text-[#5942FF]">OUTPICK</Link><p className="mt-2">밖으로, 더 멀리</p></div><PhotoFooterLinks/></footer>}
export default function HomePage(){
  const params=useSearchParams();
  const legacyKeys = ['query','region','category','season','environment','sort','lat','lng','level','south','west','north','east','withdrawn'];
  return legacyKeys.some(key => params.has(key)) ? <PlaceExplorer/> : <DiscoveryHome/>;
}

function DiscoveryHome() {
  const catalog = usePlaceCatalog();
  const month = new Date().getMonth() + 1;
  const seasonal = month === 12 || month <= 2
    ? ['스키','아이스스케이팅','눈썰매']
    : month >= 6 && month <= 8 ? ['해수욕장','워터파크'] : ['루지·레일바이크·중력 레이싱','아이스스케이팅'];
  const photos = useQueries({queries: seasonal.map(name => {
    const ids = catalog.data?.categories.find(category => category.name === name)?.activityTypeIds ?? [];
    return {queryKey: ['home-category-image',name,ids], enabled: ids.length > 0, queryFn: ({signal}: {signal: AbortSignal}) => {
      const params = new URLSearchParams({size:'12',page:'0',sort:'name'});
      ids.forEach(id => params.append('activityTypeIds',String(id)));
      return getPlacePage(params,signal);
    }};
  })});
  const featured = photos.map(query => query.data?.items.find(place => getPlacePhoto(place)));
  const hero = featured.find(place => place !== undefined);
  const photo = hero ? getPlacePhoto(hero) : null;
  return <main className="mx-auto w-full max-w-[1200px] px-4 pt-3 text-[#17172B] sm:px-8"><HeroSection photo={photo}/>
    <section className="py-5 md:py-7"><h2 className="text-xl font-bold sm:text-2xl">어떤 활동을 즐기고 싶으세요?</h2>
      {catalog.isError?<p role="alert" className="mt-5 text-sm">카테고리를 불러오지 못했어요. <button onClick={()=>void catalog.refetch()} className="underline">다시 시도</button></p>:<div className="mt-3 grid grid-cols-3 gap-1.5 sm:grid-cols-6">{activities.map(([name,Icon])=><Link key={name} href={href(name)} className="group flex min-h-12 min-w-0 flex-col items-center justify-center rounded-lg bg-slate-50 px-1 py-2 text-center focus-visible:outline-indigo-600 hover:bg-violet-50"><span className=" text-[#5942FF] group-hover:bg-[#e8e2ff]"><Icon size={20} strokeWidth={1.6}/></span><span className="mt-1 text-xs font-medium leading-5">{name.replace(' 레이싱','레이싱')}</span>{catalog.data&&<span className="mt-1 text-xs text-slate-400">{catalog.data.categories.find(c=>c.name===name)?.publishedPlaceCount??0}곳</span>}</Link>)}</div>}</section>
    <HomeRecommendations/><section className="border-t border-slate-200 py-6 sm:py-8"><div className="flex items-center justify-between gap-4"><div><h2 className="text-xl font-bold sm:text-2xl">계절별 액티비티</h2></div><Link href="/explore/" className="shrink-0 text-sm text-[#5942FF]">전체 탐색 ↗</Link></div><div className="mt-3 grid gap-3 sm:grid-cols-3">{seasonal.map((name,i)=><SeasonCard key={name} name={name} place={featured[i]}/>)}</div><p className="mt-5 text-xs text-slate-400">계절별 활동을 소개합니다. 장소별 운영 일정과 이용 조건은 상세 안내를 확인하세요.</p></section><Footer/></main>;
}
function SeasonCard({name,place}:{name:string;place?:PlaceSummary}) {
  const photo = place && getPlacePhoto(place);
  const Icon = activities.find(([category]) => category === name)?.[1] ?? Flag;
  return <article className="min-w-0"><Link href={href(name)} className="group flex items-center gap-3">
    <div className="relative aspect-[4/3] w-20 shrink-0 overflow-hidden rounded-lg bg-[#F5F6F8]">
      {photo ? <img src={photo.url} alt="" loading="lazy" decoding="async" className="size-full object-contain"/>
        : <div className="grid h-full place-items-center text-[#5942FF]"><Icon size={40} aria-hidden="true"/></div>}
    </div><h3 className="flex flex-1 items-center justify-between font-semibold">{name}<ArrowUpRight size={18} aria-hidden="true"/></h3>
  </Link></article>;
}
