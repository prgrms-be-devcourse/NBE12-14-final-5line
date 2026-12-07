import type { PlaceBasicChangeEvidence } from '../types/adminPlace.type';
import { placeField, placeFieldLabel } from './adminPlaceStyles';

export function readPlaceBasicChangeEvidence(form: FormData): PlaceBasicChangeEvidence {
  return {
    url: String(form.get('evidenceUrl') ?? '').trim(),
    verifiedOn: String(form.get('evidenceVerifiedOn') ?? ''),
  };
}

export default function PlaceBasicChangeEvidenceFields() {
  const today = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Seoul' }).format(new Date());
  return <div className="space-y-2 border-t border-slate-200 pt-3">
    <p className="text-sm text-slate-600">바뀐 장소명이나 주소를 확인할 수 있는 공식 출처를 입력해 주세요.</p>
    <label className={placeFieldLabel}>공식 출처 URL
      <input className={placeField} name="evidenceUrl" type="url" placeholder="https://" maxLength={100} required />
    </label>
    <label className={placeFieldLabel}>출처 확인일
      <input className={placeField} name="evidenceVerifiedOn" type="date" min="1000-01-01" max={today} required />
    </label>
  </div>;
}
