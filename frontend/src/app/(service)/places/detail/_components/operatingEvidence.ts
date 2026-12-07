import { safeHttpUrl } from '@/domains/place/lib/placeLinks';
import type { PlaceRecheckHint, VerifiedPlaceFact } from '@/domains/place/types/placeApi.type';
import type { PlaceEvidence } from './CategoryPlaceDetails';
import { readOperatingSchedule } from './OperatingScheduleTable';

const operatingFields = [
  { key: 'operatingHours', label: '운영시간', aliases: ['이용시간', '운영시간조사자료'] },
  { key: 'restDays', label: '휴무일', aliases: ['쉬는날'] },
  { key: 'openingPeriod', label: '개장 기간', aliases: [] },
  { key: 'contactPhone', label: '문의전화', aliases: ['문의및안내'] },
  { key: 'feeInfo', label: '이용요금 원문', aliases: ['요금원문', 'usefeeleports', '이용요금'] },
  { key: 'booking', label: '예약 안내', aliases: ['예약조건', '예약필요여부'] },
  { key: 'restriction', label: '이용 제한', aliases: ['이용제한조건'] },
];

const scopePrefix = /^\s*[-•]?\s*\[?(평일|주말(?:\s*(?:및|[·ㆍ/])\s*공휴일)?|공휴일|주간|야간(?:\s*운영\s*시)?|일반\s*운영|오전|오후|실내(?:시설|\s*운영)?|실외(?:시설|\s*운영)?)(?=\s|\]|[:：]|$)\]?\s*(?:[:：-]\s*)?/;

function normalizeScope(scope: string) {
  const compact = scope.replace(/\s+/g, '').replace(/및|[ㆍ/]/g, '·');
  if (compact === '일반운영') return '';
  return compact.replace(/^야간운영시$/, '야간').replace(/^(실내|실외)(?:시설|운영)$/, '$1');
}

function scopes(item: PlaceEvidence) {
  const labelScope = scopePrefix.exec(item.label);
  if (labelScope) return [normalizeScope(labelScope[1])];
  const schedule = readOperatingSchedule(item.text);
  if (schedule) return schedule.columns.map(column => normalizeScope(column.label));
  const textScope = scopePrefix.exec(item.text);
  return [textScope ? normalizeScope(textScope[1]) : ''];
}

function operatingField(label: string) {
  const withoutScope = label.replace(scopePrefix, '').replace(/\s/g, '').toLowerCase();
  return operatingFields.find(field =>
    field.label.replace(/\s/g, '') === withoutScope || field.aliases.includes(withoutScope));
}

function asText(value: unknown) {
  const text = value && typeof value === 'object' && 'text' in value ? value.text : value;
  return typeof text === 'string' ? text : '';
}

export function visibleRecheckHints(hints: PlaceRecheckHint[], current: VerifiedPlaceFact[]) {
  return hints.filter(hint => {
    if (hint.kind !== 'FACT') return true;
    const label = operatingFields.find(field => field.key === hint.fieldKey)?.label;
    const previous = label && hint.previousValue ? scopes({ label, text: hint.previousValue,
      sourceUrl: '', checkedAt: '', status: 'NEEDS_REVIEW' }) : [];
    return !current.some(fact => fact.fieldKey === hint.fieldKey
      && (!previous.length || scopes({ label: label ?? '', text: asText(fact.value), sourceUrl: '',
        checkedAt: '', status: 'VERIFIED' }).some(scope => previous.includes(scope))));
  });
}

export function filterRecheckReferences(reference: PlaceEvidence[], hints: PlaceRecheckHint[]) {
  const previousPrices = hints.filter(hint => hint.kind === 'PRICE' && hint.previousValue);
  return reference.filter(item => {
    if (/요금|가격|입장료|이용료|리프트권/.test(item.label)) {
      const amounts = (item.text.match(/[\d,]+\s*원|무료/g) ?? []).map(amount => amount.replace(/[\s,]/g, ''));
      const label = item.label.replace(/\s/g, '');
      const generic = /^(?:이용)?(?:요금|가격)(?:원문|안내)?$/.test(label);
      if (previousPrices.some(price => amounts.includes(price.previousValue!.replaceAll(',', ''))
        && ((generic && amounts.length === 1) || (price.label && label.includes(price.label.replace(/\s/g, '')))))) return false;
    }
    const field = operatingField(item.label);
    if (!field) return true;
    return !hints.some(hint => hint.kind === 'OPERATING'
      || (hint.kind === 'FACT' && hint.fieldKey === field.key && (!hint.previousValue
        || scopes({ ...item, label: field.label, text: hint.previousValue }).some(scope => scopes(item).includes(scope)))));
  });
}

/** The API already orders current facts by its source and recency policy. */
export function preferVerifiedOperatingEvidence(reference: PlaceEvidence[], facts: VerifiedPlaceFact[]) {
  const coveredScopes = new Map<string, Set<string>>();
  const approved: PlaceEvidence[] = [];
  for (const fact of facts) {
    const field = operatingFields.find(field => field.key === fact.fieldKey);
    const value = asText(fact.value);
    const sourceUrl = safeHttpUrl(fact.sourceUrl);
    if (!field || !value.trim() || !sourceUrl || !fact.checkedAt) continue;

    const item = { label: field.label, text: value, sourceUrl, checkedAt: fact.checkedAt, status: 'VERIFIED' };
    const itemScopes = scopes(item);
    const covered = coveredScopes.get(field.key) ?? new Set<string>();
    if (itemScopes.some(scope => covered.has(scope))) continue;
    itemScopes.forEach(scope => covered.add(scope));
    coveredScopes.set(field.key, covered);
    approved.push(item);
  }
  return [...approved, ...reference.filter(item => {
    const field = operatingField(item.label);
    const covered = field && coveredScopes.get(field.key);
    return !covered || !scopes(item).some(scope => covered.has(scope));
  })];
}
