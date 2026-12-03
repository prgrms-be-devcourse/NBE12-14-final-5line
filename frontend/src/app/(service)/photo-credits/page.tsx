import { Suspense } from 'react';
import type { Metadata } from 'next';
import PhotoCredits from './PhotoCredits';

export const metadata: Metadata = { title: '이미지 출처 | OUTPICK' };

export default function PhotoCreditsPage() {
  return <main className="mx-auto max-w-3xl px-5 py-9">
    <h1 className="mb-6 text-2xl font-bold">이미지 출처</h1>
    <Suspense fallback={<p role="status">출처를 불러오는 중…</p>}><PhotoCredits/></Suspense>
  </main>;
}
