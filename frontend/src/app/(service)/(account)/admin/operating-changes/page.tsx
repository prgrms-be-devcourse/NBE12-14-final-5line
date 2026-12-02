'use client';

import AdminOperatingChanges from '@/domains/admin/components/AdminOperatingChanges';
import { useSearchParams } from 'next/navigation';
import { Suspense } from 'react';

export default function Page() {
  return <Suspense fallback={<p role="status">검수 후보를 불러오고 있어요.</p>}><OperatingChangesRoute /></Suspense>;
}

function OperatingChangesRoute() {
  const rawId = useSearchParams().get('placeId');
  const id = Number(rawId);
  const placeId = rawId && /^[1-9]\d*$/.test(rawId) && Number.isSafeInteger(id) ? id : undefined;
  return <AdminOperatingChanges key={placeId ?? 'all'} placeId={placeId} />;
}
