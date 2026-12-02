'use client';

import PlaceArtwork from '../PlaceArtwork/PlaceArtwork';
import type { SamplePlace } from '../../types/samplePlace.type';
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

function sampleArtwork(category: string): SamplePlace['artwork'] {
  if (/해수욕|스노클|워터/.test(category)) return 'water';
  if (/스키|썰매/.test(category)) return 'snow';
  if (/아이스/.test(category)) return 'indoor';
  return 'forest';
}

function PlaceImage({ url, name, artwork, onPhotoError }: {
  url?: string;
  name: string;
  artwork: SamplePlace['artwork'];
  onPhotoError?: () => void;
}) {
  const [failed, setFailed] = useState(false);
  if (!url || failed) return <PlaceArtwork artwork={artwork} />;

  return <div className="relative aspect-[1.65] w-full overflow-hidden bg-[#f1f3f6]">
    {/* Preserve the original framing of licensed facility photos. */}
    {/* eslint-disable-next-line @next/next/no-img-element */}
    <img
      className="block size-full object-contain"
      src={url}
      alt={`${name} 시설 사진`}
      loading="lazy"
      decoding="async"
      referrerPolicy="no-referrer"
      onError={() => { setFailed(true); onPhotoError?.(); }}
    />
  </div>;
}

export default function PlacePhoto({ place, category, onPhotoError }: {
  place: PlaceSummary & { activities?: readonly { activityTypeName: string }[] };
  category?: string;
  onPhotoError?: () => void;
}) {
  const photo = getPlacePhoto(place);
  const activityNames = place.activityTypes ?? place.activities?.map(activity => activity.activityTypeName) ?? [];
  const artwork = sampleArtwork(category && category !== '전체' ? category : activityNames.join(' '));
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
