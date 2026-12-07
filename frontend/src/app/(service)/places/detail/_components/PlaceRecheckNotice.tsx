import type { PlaceRecheckHint } from '@/domains/place/types/placeApi.type';

const fieldLabels: Record<string, string> = {
  operatingHours: '이용 시간', restDays: '휴무일', contactPhone: '문의전화', feeInfo: '이용 요금',
  openingPeriod: '개장 기간', openingDate: '개장일', closingDate: '폐장일', operationStatus: '운영 여부',
  booking: '예약 안내', restriction: '이용 제한', usageRestrictions: '이용 제한', snorkelingSafety: '입수 가능 여부',
  publicHours: '이용 시간', weeklyClosure: '정기 휴무', preparation: '방문 준비', parking: '주차장',
  freeSkatingHours: '자유 스케이팅 시간', facilities: '편의시설', season: '운영 시즌',
};
const priceLabels: Record<string, string> = {
  ADMISSION: '입장료', RENTAL: '대여료', PARKING: '주차료', EXPERIENCE: '체험료', LIFT: '리프트권',
};

export default function PlaceRecheckNotice({ hints }: { hints: PlaceRecheckHint[] }) {
  if (!hints.length) return null;
  return <section aria-labelledby="place-recheck-heading" className="space-y-2 rounded-xl border border-slate-200 p-4">
    <h3 id="place-recheck-heading" className="font-semibold">확인 필요</h3>
    <ul className="space-y-2 text-sm text-slate-700">
      {hints.map(hint => {
        const label = hint.kind === 'PRICE' ? priceLabels[hint.label ?? ''] ?? hint.label ?? '이용 요금'
          : hint.kind === 'OPERATING' ? '기존 운영 안내' : fieldLabels[hint.fieldKey ?? ''] ?? '상세 정보';
        const previous = hint.kind === 'PRICE' ? hint.previousValue?.replace(/^(\d+)원$/, (_, amount) =>
          `${Number(amount).toLocaleString('ko-KR')}원`) : hint.previousValue;
        return <li key={JSON.stringify(hint)}>
          <p>{label}</p>
          {previous && hint.checkedAt && <p className="text-xs text-slate-500">
            이전 안내 · {previous} (<time dateTime={hint.checkedAt}>{hint.checkedAt.slice(0, 10).replaceAll('-', '.')}</time> 확인)
          </p>}
        </li>;
      })}
    </ul>
  </section>;
}
