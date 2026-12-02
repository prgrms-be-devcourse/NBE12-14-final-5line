'use client';

import { useState } from 'react';
import type { PlaceSummary } from '../../types/placeApi.type';
import { getLicensedFacilityPhoto } from '../../lib/placeIllustration';

export function getPlacePhoto(place: PlaceSummary) {
  const licensedPhoto = getLicensedFacilityPhoto(place);
  try {
    const image = new URL(place.representativeImage ?? '');
    const source = new URL(place.imageSourceUrl ?? '');
    if (!['http:', 'https:'].includes(image.protocol) || image.hostname !== 'tong.visitkorea.or.kr' || image.username || image.password
      || image.port && image.port !== '443' || image.search || image.hash
      || !/^\/cms\/resource(?:_photo)?\/\d+\/[a-z\d_-]+\.(jpg|jpeg|png|webp|gif|bmp)$/i.test(image.pathname)
      || source.protocol !== 'https:' || source.username || source.password || !place.imageAttribution?.trim()
      || !['Type1', 'Type3'].includes(place.imageLicense ?? '')) return licensedPhoto;
    // Legacy TourAPI records use HTTP. The same original is served over HTTPS.
    image.protocol = 'https:';
    const type = place.imageLicense === 'Type3' ? '3' : '1';
    return { url: image.href, attribution: place.imageAttribution, source: source.href,
      licenseLabel: `공공누리 제${type}유형`, licenseUrl: `https://www.kogl.or.kr/info/licenseType${type}.do` };
  } catch { return licensedPhoto; }
}

const artworkByActivity = new Map([
  ['아이스스케이팅', 'ice'],
  ['해수욕장', 'beach'],
  ['워터파크', 'waterpark'],
  ['루지', 'luge'],
  ['레일바이크', 'railbike'],
  ['중력레이싱', 'gravity'],
  ['중력 레이싱', 'gravity'],
  ['스키', 'ski'],
  ['눈썰매', 'sled'],
]);

function PlaceImage({ url, name, artwork, onPhotoError }: {
  url?: string;
  name: string;
  artwork: string;
  onPhotoError?: () => void;
}) {
  const [failed, setFailed] = useState(false);
  const showingPhoto = Boolean(url) && !failed;

  return <div className="relative aspect-[1.65] w-full overflow-hidden bg-[#f1f3f6]">
    {/* Preserve the original framing of licensed facility photos. */}
    {/* eslint-disable-next-line @next/next/no-img-element */}
    <img
      className={`block size-full ${showingPhoto ? 'object-contain' : 'object-cover'}`}
      src={showingPhoto ? url : `/place-artwork/${artwork}.jpg`}
      alt={showingPhoto ? `${name} 시설 사진` : ''}
      loading="lazy"
      decoding="async"
      referrerPolicy="no-referrer"
      onError={showingPhoto ? () => { setFailed(true); onPhotoError?.(); } : undefined}
    />
    {!showingPhoto && <span className="absolute bottom-2 right-2 rounded-md bg-slate-950/80 px-2 py-1 text-[11px] font-medium text-white">AI 예시 이미지</span>}
  </div>;
}

export default function PlacePhoto({ place, category, onPhotoError }: {
  place: PlaceSummary & { activities?: readonly { activityTypeName: string }[] };
  category?: string;
  onPhotoError?: () => void;
}) {
  const photo = getPlacePhoto(place);
  const activityNames = place.activityTypes ?? place.activities?.map(activity => activity.activityTypeName) ?? [];
  const activity = [category, ...activityNames].find(name => name && artworkByActivity.has(name));
  const artwork = (activity && artworkByActivity.get(activity)) || 'general';
  return <PlaceImage key={photo?.url ?? 'artwork'} url={photo?.url} name={place.name ?? '장소'} artwork={artwork} onPhotoError={onPhotoError}/>;
}

/** 카드 선택 버튼 밖에 배치해 링크를 중첩하지 않는다. */
export function PlacePhotoCredit({ place, className = 'mx-3 my-2 text-[11px]/[1.6]', compact = false }: {
  place: PlaceSummary;
  className?: string;
  compact?: boolean;
}) {
  const photo = getPlacePhoto(place);
  if (!photo) return null;
  const credit = new URL(photo.url).hostname === 'tong.visitkorea.or.kr' ? '© 한국관광공사' : photo.attribution;
  return <p className={`wrap-anywhere text-[#5b687d] [&>a]:text-[#4552a0] [&>a]:underline [&>a]:underline-offset-2 ${className}`}>
    {!compact && `${photo.attribution} · `}
    <a href={photo.source} target="_blank" rel="noopener noreferrer" title={compact ? photo.attribution : undefined}>
      {compact ? credit : '사진 출처'}
    </a> ·{' '}
    <a href={photo.licenseUrl} target="_blank" rel="noopener noreferrer">{photo.licenseLabel}</a>
  </p>;
}
