'use client';

import { PlacePresence } from '@/domains/presence/PresenceIndicators';
import Link from 'next/link';
import './VisitLayout.css';
import KakaoPlaceMap from '@/domains/place/components/KakaoPlaceMap/KakaoPlaceMap';
import { compactPlaceAddress } from '@/domains/place/lib/placeCardDisplay';
import PlaceMedia from '../PlaceMedia';
import PlaceDetailNavigation from '../PlaceDetailNavigation';
import MarineCommonNotice from '../MarineCommonNotice';
import ResearchEvidencePanel from '../ResearchEvidencePanel';
import { useSearchParams } from 'next/navigation';
import { useEffect } from 'react';
import PhotoFooterLinks from '../../../../_components/PhotoFooterLinks';
import { getPlacePhoto } from '@/domains/place/components/PlacePhoto/PlacePhoto';
import CopyPlaceLinkButton from '@/domains/place/components/CopyPlaceLinkButton/CopyPlaceLinkButton';
import { usePlaceDetail } from '@/domains/place/hooks/usePlaces';
import { environmentLabel, seasonLabel } from '@/domains/place/api/placeApi';
import { safeHttpUrl } from '@/domains/place/lib/placeLinks';
import { ApiError } from '@/shared/lib/http/apiError';
import { getListReturnUrl, scrollToPlaceNotice } from '@/domains/place/lib/placeNavigation';
import PlaceReviews from '@/domains/review/components/PlaceReviews/PlaceReviews';
import PlaceReportForm, { ReportSectionProvider } from '../PlaceReportForm';
import { CompareButton } from '@/domains/place/comparison/CompareSelection';
import FavoritePlaceButton from '../FavoritePlaceButton';
import { placeFactsClassName } from '../OperatingInfoPanel/OperatingInfoPanel';
import FisheryProtectionPanel from '../FisheryProtectionPanel/FisheryProtectionPanel';
import VisitDatePrices from '../VisitDatePrices';
import PlaceVerifiedPricePanel from '../PlaceVerifiedPricePanel/PlaceVerifiedPricePanel';
import PlaceActivityDetailsPanel from '../PlaceActivityDetailsPanel/PlaceActivityDetailsPanel';
import SnorkelingSafetyPanel from '../SnorkelingSafetyPanel/SnorkelingSafetyPanel';


const emptyClassName = 'py-[70px] text-center md:px-5 md:py-[100px]';
const emptyTitleClassName = 'mt-5 text-[26px] font-bold';
const emptyTextClassName = 'mt-4 text-[13px] text-[#718096]';
const sectionClassName = 'my-4 border-t border-slate-200 py-4 [&>p]:mt-2.5 [&>p]:text-[13px]/[1.9] [&>p]:text-[#718096]';
const sectionHeadingClassName = 'mb-[18px] text-[18px] font-bold';

export default function PlaceDetail({ staticId, indexedPlaceIds = [] }: { staticId?: number; indexedPlaceIds?: number[] } = {}) {
  const params = useSearchParams();
  const ids = params.getAll('id');
  const id = staticId ?? (ids.length === 1 && /^[1-9]\d*$/.test(ids[0]) ? Number(ids[0]) : NaN);
  const validId = Number.isSafeInteger(id) && id > 0;
  const detail = usePlaceDetail(id);
  const place = detail.data;
  const failure = detail.error instanceof ApiError ? detail.error.details : null;
  const missing = !validId || failure?.kind === 'http' && failure.status === 404;
  const homepage = safeHttpUrl(place?.homepage ?? null);
  const returnUrl = getListReturnUrl(params.get('returnTo'));
  const search = params.toString();
  const recheckHints = place?.verifiedDetails?.recheckHints;
  const verifiedPhone = place?.verifiedDetails?.operating.contactPhone;
  const phoneNeedsReview = recheckHints?.some(hint => hint.kind === 'OPERATING' || hint.fieldKey === 'contactPhone');
  const phone = typeof verifiedPhone === 'string' ? verifiedPhone.trim()
    : phoneNeedsReview ? undefined : place?.operatingInfo?.contactPhone?.trim();
  const phoneHref = phone && /^[+\d\s()-]+$/.test(phone) ? `tel:${phone.replace(/[^+\d]/g, '')}` : null;
  const hideRentals = place?.activities.some(a => ['워터파크', '아이스스케이팅'].includes(a.activityTypeName));
  const registeredPrices = (place?.verifiedDetails?.prices ?? []).filter(p => !(hideRentals && p.priceKind === 'RENTAL'));
  const hasRegisteredAdmission = registeredPrices.some(price =>
    price.priceKind === 'ADMISSION' && (price.freeOfCharge || price.amountKrw !== null));
  const isMarine = place?.activities.some(activity => ['해수욕장', '스노클링'].includes(activity.activityTypeName)) ?? false;

  useEffect(() => {
    if (!place?.notices) return;

    scrollToPlaceNotice();
    window.addEventListener('hashchange', scrollToPlaceNotice);
    return () => window.removeEventListener('hashchange', scrollToPlaceNotice);
  }, [search, place?.notices]);

  return (
    <div className="[&_a:focus-visible]:outline-3 [&_a:focus-visible]:outline-offset-4 [&_a:focus-visible]:outline-[#5147ff]">
      <main className="visit-layout mx-auto max-w-[1240px] px-4 pt-2 pb-24 sm:px-7 md:pb-8">
        <Link className="inline-block py-2 text-[13px] text-[#6156cc] no-underline" href={returnUrl} scroll={false}>← 장소 목록으로 돌아가기</Link>
        {missing ? (
          <section className={emptyClassName}>

            <h1 className={emptyTitleClassName}>장소를 찾을 수 없어요</h1>
            <p className={emptyTextClassName}>장소 주소를 확인하거나 목록에서 다른 장소를 찾아보세요.</p>
          </section>
        ) : detail.isError ? (
          <section className={emptyClassName} role="alert"><h1 className={emptyTitleClassName}>장소 정보를 불러오지 못했어요</h1><p className={emptyTextClassName}>서버 연결을 확인하고 다시 시도해 주세요.</p><button type="button" className="mt-5 inline-block rounded-lg bg-[#5147ff] p-3 text-center text-xs text-white" onClick={() => void detail.refetch()}>다시 시도</button></section>
        ) : !place ? <p role="status">장소 정보를 불러오고 있어요.</p> : (
          <ReportSectionProvider>
            {place.name?.startsWith('[데모]') && <p className="mt-5 rounded-lg bg-[#f5f4ff] px-4 py-3 text-xs/[1.8] text-[#716a9b]">개발용 가상 장소 · 실제 시설·주소·운영 정보가 아닙니다.</p>}
            <div className="mt-2 mb-3 grid grid-cols-1 items-center gap-3 md:grid-cols-2 md:gap-7">
              <div className="md:col-start-2 md:row-start-1">
                <nav aria-label="경로 탐색" className="flex flex-wrap items-center gap-2 text-xs text-slate-500"><Link href="/">홈</Link><span aria-hidden="true">›</span><Link href="/explore/">탐색</Link>{place.activities[0] && <><span aria-hidden="true">›</span><Link href={`/explore/?category=${encodeURIComponent(place.activities[0].activityTypeName)}`}>{place.activities[0].activityTypeName}</Link></>}</nav>
                <p className="mt-1.5 text-sm text-slate-600">{compactPlaceAddress(place.address)}</p>
                <h1 className="mt-1 text-[25px] font-extrabold tracking-[-1.5px] md:text-[clamp(28px,3vw,42px)]">{place.name ?? '이름 미확인'}</h1>

                <div className="mt-2 flex flex-wrap gap-1">{place.activities.map(activity => <span key={activity.placeActivityId} className="rounded-md bg-[#f3f2ff] px-2.5 py-1.5 text-[12px] text-[#6156cc]">{activity.activityTypeName}</span>)}</div>
                <PlacePresence id={place.id} />
                <div className="mt-3 flex flex-wrap items-start gap-2">
                  <CompareButton id={place.id} name={place.name} activities={place.activities.map(a=>a.activityTypeName)}/><FavoritePlaceButton placeId={place.id} />
                  <CopyPlaceLinkButton label="장소 링크 복사" path={staticId || indexedPlaceIds.includes(place.id) ? `/places/p/${place.id}/` : `/places/detail/?id=${place.id}`} />
                </div>
              </div>
              <div className="row-start-1 min-w-0 [&>div]:rounded-[18px] md:col-start-1"><PlaceMedia key={place.id} place={place} /></div>
            </div>

            <div className="mb-2 flex flex-wrap gap-2 [&>a]:rounded-xl [&>a]:border [&>a]:border-[#e5e3ef] [&>a]:px-5 [&>a]:py-3 [&>a]:text-sm [&>a]:font-semibold [&>a]:text-[#5942FF] [&>a:hover]:bg-[#F3F0FF]">
              {place.activities.some(activity => activity.activityTypeName === '스키') &&
                <>
                  <Link href={`/places/slopes/?id=${place.id}`}>슬로프 안내</Link>
                  <Link href={`/places/slopes/?id=${place.id}#ski-price-heading`}>리프트권·장비 대여</Link>
                </>}

              {phoneHref && <a href={phoneHref}>전화하기</a>}
              {homepage && <a href={homepage} target="_blank" rel="noopener noreferrer">홈페이지 ↗</a>}
            </div>
            <PlaceDetailNavigation key={`navigation-${place.id}`} hasNotices={place.notices.length > 0}/>
            <div id="place-information" className="scroll-mt-40 grid grid-cols-1 items-start gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(250px,.46fr)] lg:gap-10">
              <div className="min-w-0">
                {place.activities.some(activity => activity.activityTypeName === '스노클링') &&
                  <SnorkelingSafetyPanel placeId={place.id}
                    activityDetails={place.verifiedDetails?.activityDetails ?? {}} />}
                {place.activities.some(activity => activity.activityTypeName === '스노클링') &&
                  <FisheryProtectionPanel placeId={place.id} name={place.name} address={place.address}
                    latitude={place.latitude} longitude={place.longitude}
                    managementPhone={phone ?? null}
                    phoneVerified={typeof verifiedPhone === 'string' || (!phoneNeedsReview && place.operatingInfo?.verificationStatus === 'VERIFIED')} />}
                <ResearchEvidencePanel placeId={place.id} activities={place.activities.map(activity => activity.activityTypeName)} operatingInfo={place.operatingInfo}
                  verifiedFacts={place.verifiedDetails?.facts}
                  recheckHints={recheckHints}
                  homepage={homepage} placeName={place.name}
                  admissionPanel={!isMarine && (registeredPrices.length > 0 || place.activities.some(activity => ['워터파크','스키','눈썰매'].includes(activity.activityTypeName))) ? <>
                    <PlaceVerifiedPricePanel prices={registeredPrices} />
                    {place.activities.some(activity => ['워터파크','스키','눈썰매'].includes(activity.activityTypeName)) && <VisitDatePrices placeId={place.id} excludeRentals={hideRentals} />}
                  </> : undefined} verifiedPriceAvailable={hasRegisteredAdmission} />
                <PlaceActivityDetailsPanel activities={place.activities.map(activity => activity.activityTypeName)}
                  facts={place.verifiedDetails?.activityDetails ?? {}} operating={place.verifiedDetails?.operating ?? {}} />
                {place.description?.trim() && <section className={sectionClassName} aria-labelledby="place-introduction">
                  <h2 className={sectionHeadingClassName} id="place-introduction">장소 소개</h2>
                  {place.description?.trim() && (place.description.length > 100 ? <details className="group text-sm leading-7 text-slate-600"><summary className="cursor-pointer list-none rounded focus-visible:outline-2 focus-visible:outline-[#5942FF]"><span className="block group-open:hidden">{place.description.slice(0, 100)}…</span><span className="mt-2 block text-xs font-semibold text-[#5942FF] group-open:hidden">소개 더 보기 ↓</span><span className="hidden text-xs font-semibold text-[#5942FF] group-open:block">소개 접기 ↑</span></summary><p className="mt-3 whitespace-pre-line">{place.description}</p></details> : <p>{place.description}</p>)}
                </section>}
                {place.activities.length > 0 && <section className={sectionClassName} aria-labelledby="place-activities">
                  <h2 className={sectionHeadingClassName} id="place-activities">즐길 수 있는 활동</h2>
                  <ul className="list-none p-0">{place.activities.map(activity => (
                    <li key={activity.placeActivityId} className="flex flex-wrap items-baseline gap-x-3 py-1">
                      <h3 className="text-[14px] font-bold">{activity.activityTypeName}</h3>
                      <p className="text-xs/[1.7] text-[#718096]">{environmentLabel(activity.environmentType)} · {activity.seasons.length ? activity.seasons.map(seasonLabel).join(' · ') : '시즌 미확인'}</p>
                    </li>
                  ))}</ul>

                </section>}
                {isMarine && <MarineCommonNotice />}
                {place.latitude !== null && place.longitude !== null && <section className={sectionClassName} aria-labelledby="place-location"><h2 id="place-location" className={sectionHeadingClassName}>위치 지도</h2>{place.address && <p>{place.address}</p>}<div className="relative mt-4 h-[300px] overflow-hidden rounded-xl"><KakaoPlaceMap places={[{id:place.id,name:place.name ?? '장소',latitude:place.latitude,longitude:place.longitude}]} selection={null} onSelect={()=>{}}/></div></section>}
                {place.notices.length > 0 && <section className={sectionClassName} aria-labelledby="place-notices">
                  <h2 className={sectionHeadingClassName} id="place-notices">운영 공지</h2>
                  {place.notices.map(notice => (
                    <article className="mt-3 rounded-lg border border-[#e9edf3] p-4 text-[13px]"
                      data-place-notice-id={notice.placeNoticeId} key={notice.placeNoticeId}>
                      <h3 className="font-bold">{notice.title ?? '공지'}</h3>
                      <p className="mt-2 leading-[1.8] whitespace-pre-wrap text-[#718096]">{notice.content}</p>
                    </article>
                  ))}
                </section>}

              </div>
              <aside className="rounded-[14px] border border-[#e9edf3] bg-[#fafbfe] p-[25px] md:sticky md:top-[calc(var(--service-header-height)+24px)]" aria-labelledby="visit-information">
                <h2 className={sectionHeadingClassName} id="visit-information">방문 전 확인하세요</h2>
                <dl className={placeFactsClassName}>
                  {place.address?.trim() && <div><dt>상세 주소</dt><dd>{place.address} <CopyPlaceLinkButton label="주소 복사" text={place.address}/></dd></div>}
                  {place.operationStatus && place.operationStatus !== 'UNVERIFIED' && <div><dt>현재 운영 여부</dt><dd>{place.operationStatus}</dd></div>}
                  {homepage && <div><dt>공식 홈페이지</dt><dd><a href={homepage} target="_blank" rel="noopener noreferrer">공식 안내 열기 ↗</a></dd></div>}
                </dl>
                {place.latitude !== null && place.longitude !== null && <a className="mt-5 hidden rounded-lg bg-[#5147ff] p-3 text-center text-xs text-white md:block" target="_blank" rel="noopener noreferrer" href={`https://map.kakao.com/link/to/${encodeURIComponent(place.name ?? '장소')},${place.latitude},${place.longitude}`}>카카오맵 길찾기 ↗</a>}

                <a href="tel:119" className="mt-4 block rounded-lg bg-red-50 p-3 text-center text-sm font-semibold text-red-600">긴급 신고 119</a>
                <div className="mt-5 grid gap-3">

                  <PlaceReportForm placeId={place.id} />
                </div>
              </aside>
            </div>
            <PlaceReviews placeId={place.id} />
            <div className="fixed inset-x-0 bottom-0 z-20 flex items-center justify-between gap-3 border-t border-[#ececf2] bg-white px-5 pt-3 pb-[calc(env(safe-area-inset-bottom)+12px)] md:hidden">
              <FavoritePlaceButton placeId={place.id} iconOnly placeName={place.name}/>
              {place.latitude !== null && place.longitude !== null && <a href={`https://map.kakao.com/link/to/${encodeURIComponent(place.name ?? '장소')},${place.latitude},${place.longitude}`} target="_blank" rel="noopener noreferrer" className="flex min-h-11 flex-1 items-center justify-center rounded-full bg-[#5942FF] text-sm font-semibold text-white">길찾기 ↗</a>}
            </div>
            {place.sources.some(source => safeHttpUrl(source.url) && safeHttpUrl(source.url) !== getPlacePhoto(place)?.source) && <section aria-labelledby="place-sources" className="mt-10 border-t border-[#e9edf3] py-5 text-[12px]/6 text-[#5b687d]">
              <h2 id="place-sources" className="mb-2 text-xs font-semibold">장소 정보 출처</h2>
              {[...new Map(place.sources.filter(source => safeHttpUrl(source.url) && safeHttpUrl(source.url) !== getPlacePhoto(place)?.source).map(source => [safeHttpUrl(source.url), source])).values()].map(source => <p key={source.sourceRecordId}><a href={safeHttpUrl(source.url)!} target="_blank" rel="noopener noreferrer" className="underline underline-offset-2">출처 안내 열기 ↗</a>{source.verifiedAt && <span> · 자료 확인일 <time dateTime={source.verifiedAt}>{source.verifiedAt.replace('T', ' ')}</time></span>}</p>)}
            </section>}
            <ResearchEvidencePanel placeId={place.id} operatingInfo={place.operatingInfo} verifiedFacts={place.verifiedDetails?.facts}
              recheckHints={recheckHints} sourcesOnly/>
          </ReportSectionProvider>
        )}
        <footer className="mt-10 border-t border-[#e9edf3] py-6 text-[11px] text-[#8793a7]"><PhotoFooterLinks placeId={place?.id}/></footer>
      </main>
    </div>
  );
}
