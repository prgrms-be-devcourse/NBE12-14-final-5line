import type { Metadata } from 'next';
import { Suspense } from 'react';
import WaterparkAttractions from './WaterparkAttractions';

export const metadata: Metadata = { title: '워터파크 어트랙션 | OUTPICK' };

export default function AttractionsPage() {
  return <Suspense fallback={<p role="status" className="p-6">시설 정보를 준비하고 있어요.</p>}><WaterparkAttractions /></Suspense>;
}
