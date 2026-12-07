import { ExternalLink } from 'lucide-react';
import { safeHttpUrl } from '@/domains/place/lib/placeLinks';

export default function ReviewPlaceHomepageLink({ homepage, placeName }: {
  homepage?: string | null;
  placeName: string;
}) {
  const href = safeHttpUrl(homepage ?? null);
  if (!href) return null;

  return <a href={href} target="_blank" rel="noopener noreferrer"
    aria-label={`${placeName} 공식 홈페이지 (새 탭)`} title="공식 홈페이지 (새 탭)"
    className="inline-flex size-8 shrink-0 items-center justify-center rounded-md text-slate-600 hover:bg-slate-100 hover:text-indigo-700 focus-visible:outline-2 focus-visible:outline-indigo-600">
    <ExternalLink size={16} aria-hidden="true" />
  </a>;
}
