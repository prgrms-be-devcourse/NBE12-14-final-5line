import type { Metadata } from 'next';
import { Suspense } from 'react';
import SkiSlopes from './SkiSlopes';

export const metadata: Metadata = { title: '스키 슬로프 안내 | OUTPICK' };

export default function SkiSlopesPage() {
  return <Suspense fallback={<p role="status" className="p-6">슬로프 정보를 불러오고 있어요.</p>}><SkiSlopes /></Suspense>;
}
