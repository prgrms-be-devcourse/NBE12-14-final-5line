'use client';

import { useState, type ReactNode } from 'react';
import { useQuery } from '@tanstack/react-query';
import { apiClient } from '@/shared/lib/http/apiClient';
import type { VerifiedPlacePrice } from '@/domains/place/types/placeApi.type';
import PlaceVerifiedPricePanel from './PlaceVerifiedPricePanel/PlaceVerifiedPricePanel';

export default function VisitDatePrices({
  placeId, initialDate = '', inline = false, emptyContent, excludeRentals = false,
}: { placeId: number; initialDate?: string; inline?: boolean; emptyContent?: ReactNode; excludeRentals?: boolean }) {
  const [visitDate, setVisitDate] = useState(initialDate);
  const { data, isFetching, isError } = useQuery({
    queryKey: ['place-verified-prices', placeId, visitDate],
    enabled: Boolean(visitDate),
    queryFn: async ({ signal }) => (await apiClient.get<{ prices: VerifiedPlacePrice[] }>(
      `/api/v1/places/${placeId}/verified-details`, { params: { visitDate }, signal }
    )).data.prices,
  });
  const prices = data?.filter(price => (!excludeRentals || price.priceKind !== 'RENTAL') && (price.freeOfCharge || price.amountKrw !== null)) ?? [];
  const content = <>
    <label className="mt-4 flex flex-wrap items-center gap-3 text-sm">
      방문 예정일
      <input type="date" value={visitDate} onChange={event => setVisitDate(event.target.value)}
        className="min-h-11 rounded-lg border border-slate-300 px-3" />
    </label>
    {isFetching && <p role="status" className="mt-3 text-sm">요금을 불러오고 있어요.</p>}
    {isError && <p role="alert" className="mt-3 text-sm">요금을 불러오지 못했어요.</p>}
    {prices.length > 0 && <PlaceVerifiedPricePanel prices={prices} />}
    {prices.length === 0 && !isFetching && (emptyContent ?? (data &&
      <p className="mt-3 text-sm text-slate-600">선택한 날짜의 정상 요금은 공식 안내에서 확인해 주세요.</p>))}
  </>;
  if (inline) return content;
  return <details className="my-5 rounded-xl border border-slate-200 p-4">
    <summary className="cursor-pointer text-sm font-semibold">방문일 기준 요금 확인</summary>
    {content}
  </details>;
}
