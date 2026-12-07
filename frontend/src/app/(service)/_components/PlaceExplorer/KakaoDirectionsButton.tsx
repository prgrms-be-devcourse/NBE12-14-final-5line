'use client';
import { useId, useState } from 'react';
export default function KakaoDirectionsButton({ place }: { place: { name: string | null; latitude: number | null; longitude: number | null } }) {
  const tooltipId = useId();
  const [dismissed, setDismissed] = useState(false);
  if (place.latitude === null || place.longitude === null || !Number.isFinite(place.latitude) || !Number.isFinite(place.longitude)) return null;
  return <span className="group/directions relative shrink-0" onMouseEnter={() => setDismissed(false)} onFocusCapture={() => setDismissed(false)} onKeyDown={event => { if (event.key === 'Escape') setDismissed(true); }}>
    <a href={`https://map.kakao.com/link/to/${encodeURIComponent(place.name ?? '장소')},${place.latitude},${place.longitude}`} target="_blank" rel="noopener noreferrer" aria-label={`${place.name ?? '장소'} 카카오맵 길찾기 (새 창)`} aria-describedby={dismissed ? undefined : tooltipId} className="inline-flex size-9 shrink-0 items-center justify-center rounded-full border border-white/80 bg-white/95 text-[#0878f9] no-underline shadow-sm hover:bg-[#F3F0FF] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#5147ff]">
      <svg aria-hidden="true" viewBox="0 0 24 24" width="22" height="22">
        <path fill="currentColor" fillRule="evenodd" d="M12 1.5a8.1 8.1 0 0 0-8.1 8.1c0 4.9 5.5 11.1 7.4 13a1 1 0 0 0 1.4 0c1.9-1.9 7.4-8.1 7.4-13A8.1 8.1 0 0 0 12 1.5Zm0 4.8a3.25 3.25 0 1 1 0 6.5 3.25 3.25 0 1 1 0-6.5Z"/>
      </svg>
    </a>
    {!dismissed && <span id={tooltipId} role="tooltip" className="invisible absolute right-0 top-full z-20 pt-1 opacity-0 group-focus-within/directions:visible group-focus-within/directions:opacity-100 group-hover/directions:visible group-hover/directions:opacity-100"><span className="block rounded-lg bg-[#17172B] px-3 py-2 text-[11px] whitespace-nowrap text-white">카카오맵 길찾기</span></span>}
  </span>;
}
