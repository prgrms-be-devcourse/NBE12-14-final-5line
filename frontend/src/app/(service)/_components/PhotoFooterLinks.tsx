import Link from 'next/link';

export default function PhotoFooterLinks({ placeId }: { placeId?: number }) {
  return <nav aria-label="서비스 정보" className="ml-auto flex flex-wrap items-center justify-end gap-x-4 text-xs text-slate-600">
    <Link className="inline-flex min-h-11 items-center hover:underline" href={placeId ? `/photo-credits/?place=${placeId}` : '/photo-credits/'}>이미지 출처</Link>
    <Link className="inline-flex min-h-11 items-center hover:underline" href="/privacy/">개인정보처리방침</Link>
  </nav>;
}
