import { ReportFieldLink } from '../PlaceReportForm';
import { useId } from 'react';
import type { VerifiedPlacePrice } from '@/domains/place/types/placeApi.type';
import { safeHttpUrl } from '@/domains/place/lib/placeLinks';

const kinds: Record<string, string> = { ADMISSION: '이용권', RENTAL: '장비 대여', PARKING: '주차', FACILITY: '편의시설', EXPERIENCE: '체험' };
const units: Record<string, string> = { PERSON: '1인', VEHICLE: '차량당', EQUIPMENT: '장비', GROUP: '단체' };
const ages: Record<string, string> = { ADULT: '성인', YOUTH: '청소년', CHILD: '어린이' };
const days = new Map([['WEEKDAY', '평일'], ['WEEKEND', '주말'], ['WEEKEND_HOLIDAY', '주말·공휴일'], ['SATURDAY_HOLIDAY', '토요일·공휴일'], ['HOLIDAY', '공휴일']]);

function priceLabel(price: VerifiedPlacePrice) {
  const details = [
    price.equipmentType && !price.ticketName?.includes(price.equipmentType) && price.equipmentType,
    price.durationMinutes != null && !/\d+\s*(?:시간|분)/.test(price.ticketName ?? '') &&
      (price.durationMinutes % 60 === 0 ? `${price.durationMinutes / 60}시간` : `${price.durationMinutes}분`),
    price.useCount != null && !/\d+\s*회/.test(price.ticketName ?? '') && `${price.useCount}회`,
    price.passengerCount != null && !/\d+\s*인승/.test(price.ticketName ?? '') && `${price.passengerCount}인승`,
    price.priceUnit && (units[price.priceUnit] ?? price.priceUnit),
  ].filter(Boolean);
  const ticket = price.ticketName || price.equipmentType || kinds[price.priceKind] || price.priceKind;
  const age = price.ageBand && (ages[price.ageBand] ?? price.ageBand);
  const conditions = [
    price.seasonLabel,
    price.validFrom && price.validUntil
      ? `${price.validFrom} ~ ${price.validUntil}`
      : price.validFrom ? `${price.validFrom}부터` : price.validUntil && `${price.validUntil}까지`,
    price.residencyCondition,
    price.equipmentIncluded === true && '장비 포함',
    price.equipmentIncluded === false && '장비 별도',
    price.mandatoryExtraCost && '필수 추가 비용',
    typeof price.additionalConditions === 'string' && price.additionalConditions,
  ].filter(Boolean);
  return {
    title: age ? `${ticket} · ${age}` : ticket,
    description: [...new Set([...details.filter(detail => detail !== ticket), ...conditions])].join(' · '),
  };
}

export default function PlaceVerifiedPricePanel({ prices }: { prices: VerifiedPlacePrice[] }) {
  const heading = useId();
  const visible = prices.filter(price => price.freeOfCharge || price.amountKrw != null);
  if (!visible.length) return null;

  const groups = Map.groupBy(visible, price => JSON.stringify([price.priceKind, Boolean(price.dayType)]));
  const sources = [...new Set(visible.map(price => safeHttpUrl(price.sourceUrl)).filter((value): value is string => Boolean(value)))];

  return <section aria-labelledby={heading} className="my-5 space-y-4 border-t border-slate-200 py-4">
    <h2 id={heading} className="text-[17px] font-semibold">확인된 정상 이용요금</h2><ReportFieldLink field="요금"/>
    {[...groups].map(([groupKey, items]) => {
      const kind = items[0].priceKind;
      items.sort((a,b) => (a.durationMinutes ?? Infinity) - (b.durationMinutes ?? Infinity));
      const groupedRows = Map.groupBy(items, price => {
        const { title, description } = priceLabel(price);
        return JSON.stringify([title, description, price.priceType, price.additionalConditions]);
      });
      const presentDays = new Set(items.map(price => price.dayType ?? ''));
      const columns = [...days.keys(), ...[...presentDays].filter(day => !days.has(day))].filter(day => presentDays.has(day));
      const descriptions = new Set(items.map(item => priceLabel(item).description));
      const commonDescription = groupedRows.size > 1 && descriptions.size === 1 ? priceLabel(items[0]).description : '';
      return <div key={groupKey}>
        <h3 className="mb-2 text-sm font-semibold text-[#182238]">{kinds[kind] ?? kind}</h3>
        <div className="overflow-x-auto">
          <table className="w-full min-w-full border-collapse text-sm leading-5">
            <caption className="sr-only">{kinds[kind] ?? kind} 요금표</caption>
            <thead><tr className="bg-[#F5F6F8] text-xs text-[#526178]">
              <th scope="col" className="w-full min-w-24 rounded-l-lg px-3 py-2 text-left font-medium">구분</th>
              {columns.map(day => <th key={day} scope="col" className="whitespace-nowrap px-2 py-2 text-right font-medium last:rounded-r-lg sm:px-3">{days.get(day) ?? (day || '요금')}</th>)}
            </tr></thead>
            <tbody>{[...groupedRows].map(([key, row]) => {
              const { title, description } = priceLabel(row[0]);
              return <tr key={key} className="border-b border-[#E5E8EF] align-top last:border-0">
                <th scope="row" className="break-keep px-3 py-2.5 text-left font-medium text-[#182238]">
                  {title}
                  {description && !commonDescription && <span className="mt-1 block text-xs font-normal leading-5 text-[#526178] [overflow-wrap:anywhere]">{description}</span>}
                </th>
                {columns.map(day => {
                  const amounts = [...new Set(row.filter(price => (price.dayType ?? '') === day).map(price =>
                    price.freeOfCharge ? '무료' : `${price.amountKrw!.toLocaleString('ko-KR')}원`
                  ))];
                  return <td key={day} className="whitespace-nowrap px-2 py-2.5 text-right font-semibold tabular-nums text-[#182238] sm:px-3">
                    {amounts.length ? amounts.map(amount => <span key={amount} className="block">{amount}</span>) : <span className="font-normal text-slate-500">—</span>}
                  </td>;
                })}
              </tr>;
            })}</tbody>
          </table>
        </div>
        {commonDescription && <p className="mt-2 text-xs leading-5 text-slate-600">{commonDescription}</p>}
      </div>;
    })}
    {sources.length > 0 && <div className="flex flex-wrap gap-x-4 gap-y-1">
      {sources.map((source, index) => <a key={source} href={source} target="_blank" rel="noopener noreferrer" className="text-xs font-medium text-[#5942FF] underline">
        공식 요금 안내{sources.length > 1 ? ` ${index + 1}` : ''} ↗
      </a>)}
    </div>}
    {visible.some(price => price.rawPriceText) && <details className="text-xs leading-6 text-[#526178]">
      <summary className="cursor-pointer text-[#5942FF]">요금 원문 및 추가 조건</summary>
      <ul className="mt-2 space-y-2">
        {[...new Set(visible.map(price => price.rawPriceText).filter(Boolean))].map(text => <li key={text} className="whitespace-pre-line break-words">{text}</li>)}
      </ul>
    </details>}
  </section>;
}
