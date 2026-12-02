'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { ExternalLink, Map } from 'lucide-react';
import { useSearchParams } from 'next/navigation';
import { usePlaceDetail } from '@/domains/place/hooks/usePlaces';
import { safeHttpUrl } from '@/domains/place/lib/placeLinks';
import { findResortGuide, type Slope } from './resortGuides';
import VisitDatePrices from '../detail/_components/VisitDatePrices';
import SkiFeeTables from './SkiFeeTables';
import { skiFeeGuides } from './skiFeeGuides';

function SlopeMap({ name, page, image, layers }: { name: string; page: string; image?: string; layers?: string[] }) {
  const [imageFailed, setImageFailed] = useState(false);
  const [loaded, setLoaded] = useState(false);
  const localMap = image?.startsWith('/ski-maps/');
  return <section aria-labelledby="slope-map-heading" className="space-y-3 rounded-2xl border border-slate-200 p-4 sm:p-5">
    <div className="flex flex-wrap items-center justify-between gap-2">
      <h2 id="slope-map-heading" className="scroll-mt-28 flex items-center gap-2 text-[17px] font-semibold"><Map className="size-4 text-indigo-700" aria-hidden="true"/>전체 슬로프 지도</h2>
      <a href={localMap && !imageFailed ? image : page} target="_blank" rel="noopener noreferrer" className="inline-flex min-h-11 items-center gap-1 text-sm font-semibold text-indigo-700">
        {localMap && !imageFailed ? '크게 보기' : image && !localMap ? '공식 지도 열기' : '공식 코스 안내 열기'} <ExternalLink className="size-4" aria-hidden="true"/>
      </a>
    </div>
    {image && !imageFailed && <>
      <a href={layers ? page : image} target="_blank" rel="noopener noreferrer" className="relative block min-h-28 overflow-hidden rounded-xl bg-slate-50"
        aria-label={`${name} ${layers ? '공식 슬로프 지도 열기' : '슬로프 지도 원본 크기로 열기'}`}>
        {/* eslint-disable-next-line @next/next/no-img-element -- 공식 사이트가 제공하는 원본 안내도이며 확대 링크를 유지한다. */}
        {!loaded && <span role="status" className="absolute inset-0 grid place-items-center text-xs text-slate-600">안내도 불러오는 중…</span>}
        <img onLoad={()=>setLoaded(true)} src={image} alt={`${name} ${localMap ? '슬로프·리프트 참고 지도' : '공식 슬로프 및 리프트 위치 안내도'}`} onError={() => setImageFailed(true)}
          referrerPolicy="no-referrer" className="block h-auto w-full" />
        {layers?.map(layer => (
          /* eslint-disable-next-line @next/next/no-img-element -- 공식 지도와 같은 비율의 코스 레이어다. */
          <img key={layer} src={layer} alt="" referrerPolicy="no-referrer" onError={() => setImageFailed(true)}
            className="pointer-events-none absolute inset-0 h-full w-full" />
        ))}
      </a>
      {localMap ? <div className="space-y-2 text-xs leading-5 text-slate-600">
        <ul aria-label="지도 범례" className="flex flex-wrap gap-x-3 gap-y-1">
          {[
            ['#087b6c', '초급'], ['#285cb5', '중·중상급'], ['#ae3e3d', '상급'],
            ['#63358a', '최상급'], ['#8b4d1f', '파크'], ['#526178', '기타 코스'],
          ].map(([color, label]) => <li key={label} className="flex items-center gap-1.5">
            <span className="inline-block w-3 border-t-2" style={{ borderColor: color }} aria-hidden="true"/>{label}
          </li>)}
          <li className="flex items-center gap-1.5"><span className="inline-block w-3 border-t-2 border-dashed border-slate-500" aria-hidden="true"/>리프트·곤돌라</li>
        </ul>
        <p>지도에 수록된 코스와 리프트 위치예요. 개방 여부는 공식 운영 안내에서 확인해 주세요.{' '}
          <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer" className="underline">© OpenStreetMap 기여자 · ODbL</a>
        </p>
      </div> : <p className="text-xs text-slate-600">{layers ? '각 코스는 공식 지도에서 확대할 수 있어요.' : '이미지를 누르면 원본 크기로 볼 수 있어요.'} 지도 제공 · {name}</p>}
    </>}
    {imageFailed && <p className="text-sm text-slate-600">미리보기를 불러오지 못했어요. 공식 지도에서 확인해 주세요.</p>}
  </section>;
}

export default function SkiSlopes() {
  const ids = useSearchParams().getAll('id');
  const id = ids.length === 1 && /^[1-9]\d*$/.test(ids[0]) ? Number(ids[0]) : NaN;
  const detail = usePlaceDetail(id);
  const place = detail.data;
  useEffect(() => {
    if (place && window.location.hash === '#ski-price-heading') {
      document.querySelector('details[data-slope-prices]')?.setAttribute('open', '');
      document.getElementById('ski-price-heading')?.scrollIntoView();
    }
  }, [place]);
  if (!Number.isSafeInteger(id) || place && !place.activities.some(activity => activity.activityTypeName === '스키')) {
    return <main className="mx-auto max-w-3xl p-6"><h1 className="text-xl font-bold">스키장을 찾을 수 없어요</h1>
      <Link href="/explore/?category=스키" className="mt-4 inline-block text-indigo-700 underline">스키장 탐색</Link></main>;
  }
  if (detail.isError) return <main className="p-6" role="alert">슬로프 정보를 불러오지 못했어요.{' '}
    <button type="button" className="underline" onClick={() => void detail.refetch()}>다시 시도</button></main>;
  if (!place) return <p role="status" className="p-6">슬로프 정보를 불러오고 있어요.</p>;

  const homepage = safeHttpUrl(place.homepage);
  const guide = findResortGuide(homepage, place.name);
  const slopes = guide?.slopes ?? [];
  const total = guide?.total ?? (slopes.length || undefined);
  const showLength = slopes.some(slope => slope.length != null);
  const showGradient = slopes.some(slope => slope.gradient != null);
  const today = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Seoul' }).format(new Date());
  const showCurrentStatus = guide?.statusDate === today;
  const showDay = showCurrentStatus && slopes.some(slope => slope.openDay !== undefined);
  const showNight = showCurrentStatus && slopes.some(slope => slope.openNight !== undefined);
  const source = guide?.source ?? homepage;
  const defaultPriceDate = guide?.firstPriceDate && today < guide.firstPriceDate ? guide.firstPriceDate : today;
  const openingOffer = guide?.openingOffer;
  const priceSource = guide?.priceGuide ?? homepage;
  const referenceFees = guide ? skiFeeGuides[guide.domain] : undefined;
  return <main className="mx-auto max-w-3xl space-y-6 px-5 py-8 sm:px-8">
    <Link href={`/places/detail/?id=${id}`} className="inline-block text-sm font-semibold text-indigo-700">← 장소 상세로 돌아가기</Link>
    <header><p className="text-sm text-slate-600">슬로프 안내</p><h1 className="mt-1 text-2xl font-bold sm:text-3xl">{place.name ?? '스키장'}</h1></header>
    <nav aria-label="슬로프 페이지 메뉴" className="flex flex-wrap gap-3 text-sm font-semibold text-indigo-700">
      {guide?.map && <a className="rounded-lg bg-indigo-50 px-3 py-2" href="#slope-map-heading">지도</a>}
      <a className="rounded-lg bg-indigo-50 px-3 py-2" href="#slope-status">코스 현황</a>
      <a className="rounded-lg bg-indigo-50 px-3 py-2" href="#ski-price-heading" onClick={() => document.querySelector('details[data-slope-prices]')?.setAttribute('open', '')}>리프트권·장비 대여</a>
    </nav>
    {guide?.map && <SlopeMap key={guide.map} name={place.name ?? '스키장'} page={guide.map} image={guide.mapImage} layers={guide.mapLayers}/>}
    <section aria-labelledby="slope-status" className="space-y-2 rounded-xl bg-slate-50 p-4 text-sm">
      <h2 id="slope-status" className="font-semibold text-slate-900">코스 및 운영 현황</h2>
      {total !== undefined && <p>{guide?.total === undefined ? '안내된 코스' : '전체 슬로프'} {total}개</p>}
      {showDay && <p>주간 개방 {slopes.filter(slope => slope.openDay).length}개 · {today} 공식 안내 기준</p>}
      <p>당일 주간·야간 운영 시간과 개방 코스는 리조트 공식 안내에서 확인해 주세요.</p>
      {source && <a href={source} target="_blank" rel="noopener noreferrer"
        className="inline-flex min-h-11 items-center font-semibold text-indigo-700 underline underline-offset-2">
        {guide ? '공식 코스·운영 안내 ↗' : '스키장 공식 홈페이지 ↗'}
      </a>}
    </section>
    {slopes.length > 0 ? <div className="overflow-x-auto rounded-xl border border-slate-200">
      <table className="w-full text-left text-sm">
        <caption className="sr-only">슬로프별 난이도와 길이</caption>
        <thead className="bg-slate-50"><tr>
          <th scope="col" className="p-3">슬로프</th><th scope="col" className="p-3">난이도</th>
          {showLength && <th scope="col" className="p-3 text-right">길이</th>}
          {showGradient && <th scope="col" className="p-3 text-right">평균 경사</th>}
          {showDay && <th scope="col" className="p-3">주간</th>}
          {showNight && <th scope="col" className="p-3">야간</th>}
        </tr></thead>
        <tbody>{slopes.map(slope => <tr key={slope.name} className="border-t border-slate-200">
          <th scope="row" className="p-3 font-semibold">{slope.name}</th><td className="p-3">{slope.difficulty ?? '—'}</td>
          {showLength && <td className="p-3 text-right tabular-nums">{slope.length == null ? '—' : `${slope.length.toLocaleString('ko-KR')} m`}</td>}
          {showGradient && <td className="p-3 text-right tabular-nums">{slope.gradient == null ? '—' : typeof slope.gradient === 'number' ? `${slope.gradient}%` : slope.gradient}</td>}
          {showDay && <td className="p-3">{statusText(slope.openDay)}</td>}
          {showNight && <td className="p-3">{statusText(slope.openNight)}</td>}
        </tr>)}</tbody>
      </table>
    </div> : <p className="rounded-xl bg-slate-50 p-4 text-sm">코스별 제원은 공식 리조트 안내에서 확인해 주세요.</p>}
    <details data-slope-prices aria-labelledby="ski-price-heading" className="space-y-3 rounded-2xl border border-slate-200 p-4 sm:p-5">
      <summary id="ski-price-heading" className="scroll-mt-28 text-[17px] font-semibold">리프트권 및 장비 대여</summary>
      {openingOffer && today <= openingOffer.date && <div className="space-y-2 rounded-xl bg-indigo-50 p-3 text-sm">
        <h3 className="font-semibold">{openingOffer.date} 개장일 한정 특가</h3>
        <dl className="space-y-1">
          <div className="flex justify-between gap-2"><dt>리프트 4시간권·야간권</dt><dd>10,000원</dd></div>
          <div className="flex justify-between gap-2"><dt>리프트 7시간권</dt><dd>20,000원</dd></div>
          <div className="flex justify-between gap-2"><dt>장비 대여</dt><dd>10,000원</dd></div>
        </dl>
        <p className="text-xs text-slate-600">대인·소인 동일. 리프트권 환급형 보증금 1,000원 별도.</p>
        <a href={openingOffer.url} target="_blank" rel="noopener noreferrer" className="text-xs font-semibold text-indigo-700 underline">개장 특가 공식 공지 ↗</a>
      </div>}
      <VisitDatePrices key={id} placeId={id} initialDate={defaultPriceDate} inline
        emptyContent={referenceFees?.tables && <SkiFeeTables guide={referenceFees} />} />
      {referenceFees && !referenceFees.tables && <SkiFeeTables guide={referenceFees} />}
      {!referenceFees && priceSource && <a href={priceSource} target="_blank" rel="noopener noreferrer"
        className="inline-flex min-h-11 items-center text-sm font-semibold text-indigo-700 underline underline-offset-2">공식 요금·예매 안내 ↗</a>}
    </details>
  </main>;
}

function statusText(open: Slope['openDay']) {
  return open === undefined ? '—' : open ? '개방' : '개방 표시 없음';
}
