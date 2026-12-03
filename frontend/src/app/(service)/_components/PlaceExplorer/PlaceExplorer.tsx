'use client';
import PhotoFooterLinks from '../PhotoFooterLinks';
import KakaoDirectionsButton from './KakaoDirectionsButton';

import Link from 'next/link';
import { CompareButton } from '@/domains/place/comparison/CompareSelection';
import FavoritePlaceButton from '../../places/detail/_components/FavoritePlaceButton';
import { Compass, Footprints, Umbrella, Waves, Flag, Mountain, Snowflake } from 'lucide-react';
import PlaceCardSkeleton from './PlaceCardSkeleton';
import MobilePlaceFilters from './MobilePlaceFilters';
import { useSearchParams } from 'next/navigation';
import { useEffect, useMemo, useRef, useState } from 'react';
import type { MouseEvent } from 'react';
import { changePlaceSearchFilters, defaultFilters, placeSearchFormId, readPlaceSearchParams, seasons } from './placeSearchParams';
import PlaceCardBody from '@/domains/place/components/PlaceCardBody';
import CopyPlaceLinkButton from '@/domains/place/components/CopyPlaceLinkButton/CopyPlaceLinkButton';
import KakaoPlaceMap, { mapMessageClassName, mapRetryButtonClassName } from '@/domains/place/components/KakaoPlaceMap/KakaoPlaceMap';
import type { PlaceMapBounds, PlaceMapSelection, PlaceMapView } from '@/domains/place/types/kakaoMap.type';
import { readPlaceMapBounds, readPlaceMapParams, writePlaceMapParams } from '@/domains/place/lib/placeMapParams';
import { usePlaces } from '@/domains/place/hooks/usePlaces';
import { getPlaceDetailUrl, rememberPlaceListPosition, takePlaceListPosition } from '@/domains/place/lib/placeNavigation';
import './PlaceExplorer.css';

type MapSearch = { from: string; to: string };
type ListWindow = { key: string; count: number; restore?: NonNullable<ReturnType<typeof takePlaceListPosition>> };
const cardBatchSize = 10;
function CategoryIcon({ name }: { name: string }) {
  const Icon = name.includes('아이스') ? Footprints : name.includes('해수욕') ? Umbrella : name.includes('워터') ? Waves : /루지|레일|레이싱/.test(name) ? Flag : name.includes('스키') ? Mountain : name.includes('썰매') ? Snowflake : Compass;
  return <Icon size={23} strokeWidth={1.6} aria-hidden="true" />;
}
const filterLabelClassName = 'min-w-0 flex-1 lg:flex-none';
const filterSelectClassName = 'w-full cursor-pointer rounded-lg border border-[#e4e9f1] bg-white px-2 py-[9px] text-[11px] lg:w-auto lg:max-w-[120px] lg:text-[12px]';
const noticeClassName = 'mt-2 mb-[22px] text-[11px]/[1.7] text-[#7f8b9c]';
const emptyClassName = 'rounded-xl border border-dashed border-[#dfe4ed] px-3 py-[70px] text-center';
const emptyHeadingClassName = 'mt-2.5 text-[17px] font-bold';
const emptyTextClassName = 'mt-2.5 text-[13px] text-[#7c899d]';
const emptyButtonClassName = 'mt-[22px] cursor-pointer rounded-lg bg-[#5147ff] px-[15px] py-2.5 text-[12px] text-white';

function countThroughCard(index: number) {
  return Math.max(cardBatchSize, Math.ceil((index + 1) / cardBatchSize) * cardBatchSize);
}

function mapSearchKey(params: URLSearchParams) {
  const key = new URLSearchParams(params);
  key.delete('sort');
  return key.toString();
}

export default function PlaceExplorer() {
  const searchParams = useSearchParams();
  const { query: search, category, region: requestedRegion, season, environment, sort } = readPlaceSearchParams(searchParams);
  const [selection, setSelection] = useState<PlaceMapSelection | null>(null);
  const [viewMode, setViewMode] = useState<'auto' | 'list' | 'map'>('auto');
  const [wide, setWide] = useState(false);
  const listScroll = useRef(0);
  useEffect(() => {
    const media = window.matchMedia?.('(min-width: 1024px)');
    if (!media) return;
    const update = () => setWide(media.matches);
    update();
    media.addEventListener('change', update);
    return () => media.removeEventListener('change', update);
  }, []);
  function switchView(next: typeof viewMode) {
    if (next === viewMode) return;
    if (!wide && viewMode !== 'map') listScroll.current = window.scrollY;
    setViewMode(next);
    if (!wide && viewMode === 'map' && next !== 'map')
      requestAnimationFrame(() => window.scrollTo({top: listScroll.current, behavior: 'instant'}));
  }
  const activeView = viewMode === 'auto' && !wide ? 'list' : viewMode;
  const mobileMap = viewMode === 'map';
  const [hoveredId, setHoveredId] = useState<number | null>(null);
  const [mapSearch, setMapSearch] = useState<MapSearch | null>(null);
  const resultsPane = useRef<HTMLElement>(null);
  const placeList = useRef<HTMLUListElement>(null);
  const listEnd = useRef<HTMLDivElement>(null);
  const mapBounds = useMemo(() => readPlaceMapBounds(searchParams), [searchParams]);
  const paramsKey = searchParams.toString();
  const listUrl = `${typeof window === 'undefined' ? '/explore/' : window.location.pathname}${paramsKey ? `?${paramsKey}` : ''}`;
  const mapView = readPlaceMapParams(searchParams);
  const areaKey = mapSearchKey(searchParams);
  const activeMapSearch = mapSearch?.to === areaKey;
  const [position,setPosition]=useState<{latitude:number;longitude:number}>();
  const [locationMessage,setLocationMessage]=useState('');
  const region = requestedRegion;
  const filters = { query: search, category, region: requestedRegion, season, environment, ...(sort==='distance'&&position?{sort,...position}:{}) };
  function changeSort(value:string){
    if(value!=='distance'){changePlaceSearchFilters({sort:value});return;}
    if(!navigator.geolocation){setLocationMessage('현재 브라우저에서는 위치를 사용할 수 없습니다.');return;}
    setLocationMessage('현재 위치를 확인하고 있습니다.');
    navigator.geolocation.getCurrentPosition(p=>{setPosition({latitude:p.coords.latitude,longitude:p.coords.longitude});changePlaceSearchFilters({sort:'distance'});setLocationMessage('현재 위치 기준 거리순입니다. 위치는 공유 링크에 포함되지 않습니다.');},()=>{setLocationMessage('위치 권한을 허용하면 거리순으로 볼 수 있습니다.');},{timeout:10000,maximumAge:60000});
  }
  const { catalog, places: placeQuery } = usePlaces(filters, mapBounds, activeMapSearch);
  const searchingArea = activeMapSearch && placeQuery.fetchStatus !== 'idle';
  const listIsPrevious = placeQuery.isPlaceholderData;
  const loading = catalog.isPending || placeQuery.isPending;
  const failed = catalog.isError || placeQuery.isError;
  const listKey = JSON.stringify([filters, mapBounds, sort]);
  const [listWindow, setListWindow] = useState<ListWindow>(() => ({ key: listKey, count: cardBatchSize }));
  const categories = ['전체', ...(catalog.data?.categories.flatMap(({ name }) =>
    name === '실내' || name === '실외' ? [] : [name]) ?? [])];
  const hasFilters = Boolean(search || category !== defaultFilters.category || region || season || environment || sort !== defaultFilters.sort);
  const locatedPlaces = useMemo(() => (placeQuery.data?.items ?? []).flatMap(place => {
    const { latitude, longitude } = place;
    if (latitude === null || longitude === null) return [];
    return [{ ...place, name: place.name ?? '이름 미확인', latitude, longitude }];
  }), [placeQuery.data]);
  const allPlaces = useMemo(() => (placeQuery.data?.items ?? []).map(place => ({...place, name: place.name ?? '이름 미확인'})), [placeQuery.data]);
  const places = sort === 'name-desc' ? allPlaces.toReversed() : allPlaces;
  const selectedIndex = places.findIndex(place => place.id === selection?.id);
  const selectedPlace = places[selectedIndex];
  const selectedCardCount = countThroughCard(selectedIndex);
  const mapSearchFinished = activeMapSearch && !searchingArea && placeQuery.isSuccess && !listIsPrevious;
  if (mapSearchFinished) {
    if (selection && !selectedPlace) setSelection(null);
    setMapSearch(null);
  } else if (mapSearch && !activeMapSearch && mapSearch.from !== areaKey) {
    setMapSearch(null);
  }

  if (!listIsPrevious && listWindow.key !== listKey) {
    setListWindow({ key: listKey, count: activeMapSearch ? selectedCardCount : cardBatchSize });
  } else if (mapSearchFinished && selectedCardCount > listWindow.count) {
    setListWindow({ ...listWindow, count: selectedCardCount });
  }
  const visibleCount = Math.min(places.length, listWindow.count);
  const hasMore = visibleCount < places.length;

  function togglePlaceSelection(nextSelection: PlaceMapSelection) {
    if (nextSelection.id === selection?.id) {
      setSelection(null);
      return;
    }

    if (nextSelection.source === 'map') {
      const index = places.findIndex(place => place.id === nextSelection.id);
      if (index < 0) return;
      const count = countThroughCard(index);
      setListWindow(current => count > current.count ? { ...current, count } : current);

    }

    setSelection(nextSelection);
  }

  function changeMapBounds(bounds: PlaceMapBounds, view: PlaceMapView) {
    const currentParams = new URLSearchParams(window.location.search);
    const params = writePlaceMapParams(currentParams, view, bounds);
    if (params.toString() !== currentParams.toString()) params.delete('page');
    const nextUrl = `${window.location.pathname}?${params}${window.location.hash}`;
    const currentUrl = `${window.location.pathname}${window.location.search}${window.location.hash}`;
    // 지도 이동은 현재 기록만 갱신해서 뒤로 가기에 지도 이동 기록이 쌓이지 않게 합니다.
    if (nextUrl === currentUrl) return;
    setMapSearch({ from: mapSearchKey(currentParams), to: mapSearchKey(params) });
    window.history.replaceState(null, '', nextUrl);
  }

  useEffect(() => {
    const sentinel = listEnd.current;
    if (!sentinel || listIsPrevious || typeof IntersectionObserver === 'undefined') return;
    const observer = new IntersectionObserver(entries => {
      if (entries.some(entry => entry.isIntersecting)) {
        setListWindow(current => current.key === listKey && current.count === visibleCount
          ? { ...current, count: visibleCount + cardBatchSize }
          : current);
      }
    });
    observer.observe(sentinel);
    return () => observer.disconnect();
  }, [hasMore, visibleCount, listIsPrevious, listKey, loading, failed]);

  useEffect(() => {
    if (loading || failed || listIsPrevious) return;
    const frame = window.requestAnimationFrame(() => {
      const restore = takePlaceListPosition(listUrl);
      if (!restore) return;
      const selectedIndex = places.findIndex(place => place.id === restore.selectedPlaceId);
      const restoredSelection = places[selectedIndex];
      if (restoredSelection) setSelection({ id: restoredSelection.id, source: 'restore' });

      const selectedCardCount = countThroughCard(selectedIndex);
      const detailIndex = places.findIndex(place => place.id === restore.placeId);
      if (!placeQuery.isFetchedAfterMount && detailIndex >= 0) {
        setListWindow({ key: listKey, count: Math.max(restore.visibleCount, detailIndex + 1, selectedCardCount), restore });
      } else if (restoredSelection) {
        setListWindow(current => ({ ...current, count: Math.max(current.count, selectedCardCount) }));
      }
    });
    return () => window.cancelAnimationFrame(frame);
  }, [loading, failed, listIsPrevious, listUrl, listKey, places, placeQuery.isFetchedAfterMount]);

  useEffect(() => {
    const restore = listWindow.restore;
    if (!restore) return;
    const frame = window.requestAnimationFrame(() => {
      const card = placeList.current?.querySelector(`[data-place-id="${restore.placeId}"]`);
      const pane = resultsPane.current;
      const options: ScrollToOptions = { top: restore.y, behavior: 'instant' };
      if (pane && getComputedStyle(pane).overflowY === 'auto') pane.scrollTo(options);
      else window.scrollTo(options);
      card?.scrollIntoView({ block: 'nearest', inline: 'nearest' });
    });
    return () => window.cancelAnimationFrame(frame);
  }, [listWindow.restore]);

  function openPlaceDetail(event: MouseEvent<HTMLAnchorElement>, placeId: number) {
    if (event.button === 0 && !event.metaKey && !event.ctrlKey && !event.shiftKey && !event.altKey) {
      if (selection?.id !== placeId) setSelection({ id: placeId, source: 'list' });
      const pane = resultsPane.current;
      const scrollTop = pane && getComputedStyle(pane).overflowY === 'auto' ? pane.scrollTop : window.scrollY;
      rememberPlaceListPosition(placeId, visibleCount, placeId, scrollTop);
    }
  }

  function retrySearch() {
    if (catalog.isError) void catalog.refetch();
    else void placeQuery.refetch();
  }

  function resetFilters() {
    changePlaceSearchFilters(defaultFilters);
    setSelection(null);
  }

  return (
    <div data-view={viewMode} className={`outpick-explorer bg-white text-[#16243b] lg:flex lg:min-h-0 lg:flex-col
        [&_:is(a,button,input,select):focus-visible]:outline-3 [&_:is(a,button,input,select):focus-visible]:outline-offset-4
        [&_:is(a,button,input,select):focus-visible]:outline-[#5147ff]`}>
      {searchParams.has('withdrawn') && <p className="mx-9 mb-4 rounded-xl bg-[#e8f7ef] px-4 py-3 text-[14px] font-bold text-[#176547] lg:shrink-0" role="status">회원 탈퇴가 완료되었습니다.{searchParams.get('socialUnlink') === 'pending' && ' 소셜 서비스의 연결 해제는 해당 서비스 계정 설정에서 확인해 주세요.'}</p>}

      <div className="border-b border-[#e9edf3] px-5 lg:shrink-0 lg:px-6 min-[68.8125rem]:px-9">
        <nav aria-label="활동 카테고리" className="flex w-full gap-6 overflow-x-auto lg:gap-7">
          {categories.map(item => (
            <button
              key={item}
              type="button"
              className="flex shrink-0 cursor-pointer flex-col items-center gap-1 border-b-2 border-transparent py-2 text-[12px] font-semibold text-[#617088]
                aria-pressed:border-[#5147ff] aria-pressed:text-[#5147ff]"
              aria-pressed={category === item}
              onClick={() => changePlaceSearchFilters({ category: item })}
            >
              <CategoryIcon name={item} />{item}
            </button>
          ))}
        </nav>
        <div role="group" aria-label="탐색 필터" className="hidden items-center gap-2 py-3 lg:flex">
          <label className={filterLabelClassName}><span className="sr-only">지역</span><select className={filterSelectClassName} value={catalog.data?.regions.find(item => item.aliases?.includes(region))?.name ?? region} onChange={event => changePlaceSearchFilters({ region: event.target.value })}>
            <option value="">지역 전체</option>
            {region && !catalog.data?.regions.some(item => item.name === region || item.aliases?.includes(region)) && <option value={region}>{region} (미제공)</option>}
            {catalog.data?.regions.map(item => <option key={item.id} value={item.name}>{item.name}</option>)}
          </select></label>
          <label className={filterLabelClassName}><span className="sr-only">계절</span><select className={filterSelectClassName} value={season} onChange={event => changePlaceSearchFilters({ season: event.target.value })}>
            <option value="">계절 전체</option>{seasons.map(item => <option key={item}>{item}</option>)}
          </select></label>
          <label className={filterLabelClassName}><span className="sr-only">장소 유형</span><select className={filterSelectClassName} value={environment} onChange={event => changePlaceSearchFilters({ environment: event.target.value })}>
            <option value="">장소 유형 전체</option><option>실내</option><option>실외</option>
          </select></label>
          {hasFilters && <button type="reset" form={placeSearchFormId} className="ml-2 cursor-pointer text-xs font-semibold text-[#6156cc]" onClick={resetFilters}>필터 초기화</button>}
        </div>
        {(region || season || environment) && <div className="flex flex-wrap gap-2 pb-2" aria-label="적용한 필터">
          {Object.entries({region, season, environment}).filter(([,value]) => value).map(([key,value]) =>
            <button key={key} type="button" aria-label={`${value} 조건 해제`} className="min-h-9 rounded-full bg-violet-50 px-3 text-xs text-violet-800" onClick={() => changePlaceSearchFilters({[key]: ''})}>{value} ×</button>)}
        </div>}
        <MobilePlaceFilters filters={{region: catalog.data?.regions.find(item => item.aliases?.includes(region))?.name ?? region,season,environment}} regions={catalog.data?.regions ?? []} seasons={seasons} onApply={changePlaceSearchFilters}/>
      </div>

      <div className="flex flex-wrap items-center gap-x-3 gap-y-1 px-4 py-2 text-xs lg:px-6">
        <div className="flex min-w-0 items-baseline gap-2"><h1 id="results-title" className="text-base font-bold tracking-tight text-[#17172B]">{search ? `‘${search}’ 검색 결과` : category === '전체' ? '장소 탐색' : category}</h1>

          <p role="status">{loading ? '장소를 불러오고 있어요' : failed ? '조회 실패' : <>검색 결과 <strong className="text-[#5147ff]">{placeQuery.data?.totalElements ?? 0}곳</strong></>}</p>
          {!loading && !failed && locatedPlaces.length !== placeQuery.data?.totalElements && <span className="text-slate-600">지도 표시 {locatedPlaces.length}곳</span>}
          <span className="sr-only" aria-live="polite">{selectedPlace && `${selectedPlace.name} 선택됨`}</span>
        </div>
        <div className="ml-auto flex items-center gap-2"><label><span className="sr-only">정렬</span><select className="max-w-[115px] cursor-pointer bg-white p-2" value={sort} onChange={event => changeSort(event.target.value)}>
          <option value="name">이름순</option><option value="distance">내 위치에서 가까운 순</option><option value="name-desc">이름 역순</option>
        </select></label>
        <CopyPlaceLinkButton label="공유하기" />
        </div>
        {locationMessage && <p role="status" className="mt-2 text-xs text-slate-600">{locationMessage}</p>}
        <div role="group" aria-label="탐색 보기 방식" className="flex items-center gap-1 rounded-lg bg-slate-100 p-1">
          {([['list','목록 보기'],['map','지도 보기'],['auto','함께 보기']] as const).map(([mode,label])=><button type="button" key={mode} aria-pressed={activeView===mode} onClick={()=>switchView(mode)} className={`min-h-9 rounded-md px-2 font-semibold aria-pressed:bg-white aria-pressed:text-indigo-700 ${mode==='auto'?'max-lg:hidden':''}`}>{label}</button>)}
        </div>
      </div>

      <main className="relative lg:grid lg:min-h-0 lg:flex-1 lg:grid-cols-[55fr_45fr] lg:grid-rows-[minmax(0,1fr)]">
        <section
          ref={resultsPane}
          aria-labelledby="results-title"
          className={`min-w-0 px-4 pt-3 pb-10 lg:overflow-y-auto lg:overscroll-y-contain lg:px-6 lg:py-4
            min-[68.8125rem]:px-7`}
        >
          {places.some(place => place.name?.startsWith('[데모]')) && <p className={noticeClassName}>[데모] 표시는 가상 장소이며 실제 시설 정보가 아닙니다.</p>}
          {searchingArea && <p className={noticeClassName} role="status">이 영역의 장소를 찾는 중</p>}
          {failed ? <div className={emptyClassName} role="alert"><h2 className={emptyHeadingClassName}>장소를 불러오지 못했어요</h2><p className={emptyTextClassName}>서버 연결을 확인하고 다시 시도해 주세요.</p><button className={emptyButtonClassName} type="button" onClick={retrySearch}>다시 시도</button></div> : loading ? <PlaceCardSkeleton /> : places.length > 0 ? (
            <ul ref={placeList} className="outpick-placeGrid grid list-none gap-x-5 gap-y-7 p-0" aria-label="장소 목록">
              {places.slice(0, visibleCount).map(place => (
                <li key={place.id} className="min-w-0">
                  <article data-place-id={place.id} onMouseEnter={() => setHoveredId(place.id)} onMouseLeave={() => setHoveredId(null)} onFocus={() => setHoveredId(place.id)} onBlur={() => setHoveredId(null)} className={`outpick-placeCard group relative h-full ${selectedPlace?.id === place.id ? 'outpick-placeCardSelected' : ''}`}>
                    <div className="absolute top-3 right-3 z-10 flex items-center gap-2"><CompareButton id={place.id} name={place.name} activities={place.activityTypes??[]}/><KakaoDirectionsButton place={place}/><FavoritePlaceButton placeId={place.id} placeName={place.name} iconOnly /></div>
                    <Link className="block h-full text-inherit no-underline" aria-label={`${place.name} 상세 보기`} href={getPlaceDetailUrl(place.id, listUrl)} onClick={event => openPlaceDetail(event, place.id)}>
                      <PlaceCardBody place={place} category={category}/>
                    </Link>
                  </article>
                </li>
              ))}
            </ul>
          ) : (
            <div className={emptyClassName}>
              <span className="text-[40px] text-[#a5a0d9]" aria-hidden="true">⌕</span>
              <h2 className={emptyHeadingClassName}>조건에 맞는 장소가 없어요</h2>
              <p className={emptyTextClassName}>지도를 이동·축소하거나 검색 조건을 바꿔 보세요.</p>
              <button className={emptyButtonClassName} type="reset" form={placeSearchFormId} onClick={resetFilters}>검색 필터 초기화</button>
            </div>
          )}
          {!loading && !failed && hasMore && <div ref={listEnd} aria-hidden="true" className="h-px" />}
          <footer className="mt-[38px] text-[10px] text-[#8995a6]"><PhotoFooterLinks/></footer>
        </section>

        <aside aria-label="장소 지도" className={'relative max-lg:h-[75dvh] max-lg:min-h-[560px] lg:border-l lg:border-l-[#e5e9ef]'}>
          <KakaoPlaceMap places={locatedPlaces} hoveredId={hoveredId} totalPlaces={placeQuery.data?.totalElements} searchingArea={searchingArea} selection={selectedPlace ? selection : null} onSelect={togglePlaceSelection} onBoundsChange={changeMapBounds} fitKey={JSON.stringify([category,region,search,season,environment])} view={mapView} hasSearchBounds={mapBounds !== null} />
          {failed && mobileMap && (
            <div className={mapMessageClassName} role="alert">
              <p>지도에 표시할 장소를 불러오지 못했어요.</p>
              <button className={mapRetryButtonClassName} type="button" onClick={retrySearch}>다시 시도</button>
            </div>
          )}
          {selectedPlace && (
            <div className="absolute inset-x-4 bottom-4 z-[2] rounded-xl border border-[#e7eae7] bg-[#fffffff5] px-5 py-[18px] shadow-[0_5px_20px_#34553a15] lg:bottom-10" aria-live="polite">
              <button type="button" onClick={()=>setSelection(null)} className="float-right min-h-10 px-2 text-xs" aria-label="장소 선택 해제">닫기</button><span className="text-[10px] text-[#6156ff]">선택한 장소</span><h3 className="mt-[3px] text-[16px] font-bold">{selectedPlace.name}</h3>
              <p className="mt-[5px] text-[11px]/[1.7] text-[#7d899a]">{selectedPlace.address ?? '주소 미확인'}</p>
              <Link className="mt-3 block border-t border-[#edf0f4] pt-2.5 text-[11px] text-[#5147ff] no-underline" href={getPlaceDetailUrl(selectedPlace.id, listUrl)} onClick={event => openPlaceDetail(event, selectedPlace.id)}>장소 상세 보기 →</Link>
            </div>
          )}
        </aside>
      </main>

    </div>
  );
}
