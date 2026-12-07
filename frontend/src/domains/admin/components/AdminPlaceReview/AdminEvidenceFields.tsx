import { useState } from 'react';
import type { AdminEvidence, EvidenceUpdate } from '../../api/adminApi';
import { placeField, placeFieldLabel } from '../adminPlaceStyles';

export type EvidenceSelection =
  | { kind: 'price'; record: AdminEvidence['prices'][number] }
  | { kind: 'fact'; record: AdminEvidence['facts'][number] };

const factLabels: Record<string, string> = {
  operatingHours: '이용 시간', restDays: '휴무일', openingDate: '개장일', closingDate: '폐장일',
  openingPeriod: '개장 기간', parking: '주차장', toilet: '화장실', amenities: '편의시설',
  restrictions: '이용 제한', contactPhone: '전화번호', usageRestrictions: '이용 제한',
  booking: '예약 안내', restriction: '이용 제한', feeInfo: '요금 안내 원문', snorkelingSafety: '스노클링 안전 정보',
};

export function evidenceFactLabel(fieldKey: string) {
  return factLabels[fieldKey] ?? fieldKey;
}

function factValue(valueJson: string) {
  try {
    const parsed: unknown = JSON.parse(valueJson);
    if (typeof parsed === 'string') return { text: parsed, structured: false };
  } catch {
    // 기존 운영 기록은 편집 화면에서 원문을 보존한다.
  }
  return { text: valueJson, structured: true };
}

export function readEvidenceUpdate(form: FormData, selection: EvidenceSelection): EvidenceUpdate {
  const field = (key: string) => String(form.get(key) ?? '').trim();
  const common = {
    sourceUrl: field('evidenceSourceUrl'), sourceKind: field('evidenceSourceKind'),
    checkedAt: field('evidenceCheckedAt'), validFrom: field('evidenceValidFrom') || null,
    validUntil: field('evidenceValidUntil') || null,
  };
  const { id, revision } = selection.record;
  if (selection.kind === 'fact') {
    const value = field('evidenceValue');
    const valueJson = factValue(selection.record.valueJson).structured ? value : JSON.stringify(value);
    JSON.parse(valueJson);
    return { factChange: { id, revision, update: { ...common, fieldKey: selection.record.fieldKey, valueJson } } };
  }
  const freeOfCharge = form.has('evidenceFree');
  return { priceChange: { id, revision, update: {
    ...common, ticketName: field('evidenceTicket') || null,
    amountKrw: freeOfCharge ? 0 : Number(field('evidenceAmount')), freeOfCharge,
  } } };
}

export default function AdminEvidenceFields({ selection, reconfirm = false }: {
  selection: EvidenceSelection; reconfirm?: boolean;
}) {
  const { record } = selection;
  const price = selection.kind === 'price' ? selection.record : undefined;
  const fact = selection.kind === 'fact' ? selection.record : undefined;
  const input = fact && factValue(fact.valueJson);
  const [free, setFree] = useState(price?.freeOfCharge ?? false);
  const [from, setFrom] = useState(record.validFrom ?? '');
  return <div className="grid gap-3 sm:grid-cols-2">
    {fact && input && <label className={`${placeFieldLabel} sm:col-span-2`}>
      {evidenceFactLabel(fact.fieldKey)}{input.structured ? ' (구조화된 값)' : ''}
      <textarea className={placeField} name="evidenceValue" rows={4} required defaultValue={input.text} />
    </label>}
    {price && <>
      <label className={placeFieldLabel}>이용권 이름
        <input name="evidenceTicket" className={placeField} maxLength={160} defaultValue={price.ticketName ?? ''} />
      </label>
      <label className={placeFieldLabel}>금액(원)
        <input name="evidenceAmount" type="number" min={0} max={2147483647} step={1} required
          disabled={free} className={placeField} defaultValue={price.amountKrw ?? ''} />
      </label>
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" name="evidenceFree" checked={free} onChange={event => setFree(event.target.checked)} />공식 무료 요금
      </label>
    </>}
    <label className={placeFieldLabel}>출처 종류
      <select className={placeField} name="evidenceSourceKind" defaultValue={record.sourceKind}>
        <option value="OFFICIAL_WEBSITE">공식 홈페이지</option>
        <option value="OFFICIAL_PUBLIC_DATA">공공데이터</option>
        <option value="OFFICIAL_TOURISM_ARTICLE">관광공사</option>
        <option value="TOUR_API">TourAPI</option>
      </select>
    </label>
    <label className={placeFieldLabel}>출처 URL
      <input className={placeField} name="evidenceSourceUrl" type="url" required maxLength={1000} defaultValue={record.sourceUrl ?? ''} />
    </label>
    <label className={placeFieldLabel}>확인 시각
      <input className={placeField} name="evidenceCheckedAt" type="datetime-local" required
        defaultValue={reconfirm ? '' : record.checkedAt?.slice(0, 16) ?? ''} />
    </label>
    <label className={placeFieldLabel}>적용 시작
      <input className={placeField} name="evidenceValidFrom" type="date" value={from} onChange={event => setFrom(event.target.value)} />
    </label>
    <label className={placeFieldLabel}>적용 종료
      <input className={placeField} name="evidenceValidUntil" type="date" min={from || undefined} defaultValue={record.validUntil ?? ''} />
    </label>
  </div>;
}
