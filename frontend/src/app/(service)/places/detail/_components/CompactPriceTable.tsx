import type { PlaceEvidence } from './CategoryPlaceDetails';
export function cleanPriceText(text:string) {
  return text.replace(/\s*·?\s*적용 기간\s*미확인\s*~\s*미확인/g,'').trim();
}
type Row={group:string;unit:string;day:string;amount:number;season?:string};

function agePrices(hour: string, adult: string, child: string, season?: string): Row[] {
  return [['성인', adult], ['어린이', child]].map(([age, amount]) => ({
    group: '리프트 이용권', unit: `${hour}시간`, day: age, amount: Number(amount.replaceAll(',', '')),
    ...(season && { season }),
  }));
}

export function parseCompactPrices(item:PlaceEvidence):Row[]|null {
  const text=cleanPriceText(item.text);
  const result:Row[]=[];
  const structured = /성인 요금 자료:\s*([\d,]+)\s*\/\s*어린이 요금 자료:\s*([\d,]+)\s*\/\s*운영시간:\s*(\d+)/g;
  const structuredRows = [...text.matchAll(structured)];
  if (structuredRows.length && !text.replace(structured, '').replace(/[\s·]/g, '')) {
    return structuredRows.flatMap(([, adult, child, hour]) => agePrices(hour, adult, child));
  }

  // Later entries inherit the adult/child order only after the first pair names both.
  const seasonal = /^(\d{2}\/\d{2})\s*:\s*(\d+)시간\s*대인\s*([\d,]+)\s*소인\s*([\d,]+)(.*)$/.exec(text);
  if (seasonal) {
    const [, season, hour, adult, child, remaining] = seasonal;
    const pairs = [...remaining.matchAll(/;\s*(\d+)시간\s*([\d,]+)\s*\/\s*([\d,]+)\s*원?/g)];
    if (!remaining.replace(/;\s*(\d+)시간\s*([\d,]+)\s*\/\s*([\d,]+)\s*원?/g, '').trim()) {
      return [[hour, adult, child], ...pairs.map(pair => pair.slice(1))]
        .flatMap(([duration, adultAmount, childAmount]) => agePrices(duration, adultAmount, childAmount, season));
    }
  }
  if(/반일/.test(text)) {
    const audience=/어린이|소인/.test(item.label)?'소인':/성인|대인/.test(item.label)?'대인':null;
    const pairs=[...text.matchAll(/(반일|주간)(?:\s*주중\s*\/\s*주말)?\s*(\d[\d,]*)\s*\/\s*(\d[\d,]*)원/g)];
    if(audience&&pairs.length) return pairs.flatMap(match=>[{group:`리프트 이용권 · ${audience}`,unit:match[1],day:'평일',amount:Number(match[2].replaceAll(',',''))},{group:`리프트 이용권 · ${audience}`,unit:match[1],day:'주말',amount:Number(match[3].replaceAll(',',''))}]);
    const byDay=/평일|주중/.test(item.label)?'평일':/주말/.test(item.label)?'주말':null;
    const byAudience=[...text.matchAll(/(반일|주간)(?:\s*리프트\s*대\/소)?\s*(\d[\d,]*)\s*\/\s*(\d[\d,]*)원/g)];
    if(byDay&&byAudience.length) return byAudience.flatMap(match=>[{group:'리프트 이용권 · 대인',unit:match[1],day:byDay,amount:Number(match[2].replaceAll(',',''))},{group:'리프트 이용권 · 소인',unit:match[1],day:byDay,amount:Number(match[3].replaceAll(',',''))}]);
  }

  const audienceHead=/(\d+(?:\s*\/\s*\d+)+)\s*시간(?:권)?/.exec(text);
  if(audienceHead && /대인|소인|성인|어린이/.test(text)) {
    const hours=audienceHead[1].split(/\s*\/\s*/);
    const body=text.slice(audienceHead.index+audienceHead[0].length);
    const vectors=[...body.matchAll(/(?:(주중|평일|주말|공휴일)\s*)?(대인|소인|성인|어린이)?\s*(\d[\d,]*(?:\s*\/\s*\d[\d,]*)+)\s*원/g)];
    let currentDay=/주말/.test(item.label)?'주말':/평일|주중/.test(item.label)?'평일':'';
    let currentAudience=/어린이|소인/.test(item.label)?'소인':/성인|대인/.test(item.label)?'대인':'';
    for(const vector of vectors) {
      currentDay=(vector[1]??currentDay).replace('주중','평일');
      currentAudience=vector[2]??currentAudience;
      const amounts=vector[3].split(/\s*\/\s*/).map(value=>Number(value.replaceAll(',','')));
      if(amounts.length!==hours.length || !currentDay || !currentAudience)return null;
      hours.forEach((hour,index)=>result.push({group:`리프트 이용권 · ${currentAudience}`,unit:`${hour}시간`,day:currentDay,amount:amounts[index]}));
    }
    if(result.length)return result;
  }

  // Explicit ticket/amount pairs retain the stated day and duration; no positional guesswork.
  const explicit=[...text.matchAll(/(?:(평일|주중|주말(?:·공휴일)?|공휴일)\s*)?(\d+)\s*시간(?:권)?\s*[:：-]?\s*(\d[\d,]*)\s*원/g)];
  if(explicit.length && !text.replace(/(?:(평일|주중|주말(?:·공휴일)?|공휴일)\s*)?(\d+)\s*시간(?:권)?\s*[:：-]?\s*(\d[\d,]*)\s*원/g,'').replace(/리프트|정상가|[\s/·,;:：-]/g,'')) {
    return explicit.map(match=>({group:'리프트 이용권',unit:`${match[2]}시간`,day:(match[1]??(/주말/.test(item.label)?'주말':/평일|주중/.test(item.label)?'평일':'요금')).replace('주중','평일'),amount:Number(match[3].replaceAll(',',''))}));
  }
  for(const segment of text.split(/\s*;\s*/)) {
    const head=/^(.*?)\b(\d+(?:\s*\/\s*\d+)+)\s*시간\s*(.*)$/.exec(segment);
    if(!head)return null;
    const hours=head[2].split(/\s*\/\s*/);
    const body=head[3];
    const matches=[...body.matchAll(/(?:(주중|평일|주말(?:·공휴일)?|공휴일)\s*)?(\d[\d,]*(?:\s*\/\s*\d[\d,]*)+)\s*원/g)];
    if(!matches.length)return null;
    const remaining=body.replace(/(?:(주중|평일|주말(?:·공휴일)?|공휴일)\s*)?(\d[\d,]*(?:\s*\/\s*\d[\d,]*)+)\s*원/g,'').replace(/정상가|[\s,]/g,'');
    if(remaining)return null;
    for(const match of matches) {
      const amounts=match[2].split(/\s*\/\s*/).map(value=>Number(value.replaceAll(',','')));
      if(amounts.length!==hours.length||amounts.some(value=>!Number.isFinite(value)))return null;
      const label=match[1]??(/주말/.test(item.label)?'주말':/평일|주중/.test(item.label)?'평일':'요금');
      hours.forEach((hour,index)=>result.push({group:/추가/.test(head[1])?'모바일 추가 시간':'리프트 이용권',unit:`${hour}시간`,day:label==='주중'?'평일':label,amount:amounts[index]}));
    }
  }
  return result;
}
export default function CompactPriceTable({items}:{items:PlaceEvidence[]}) {
  const parsed = items.flatMap(item=>parseCompactPrices(item)??[]);
  const datedKeys = new Set(parsed.filter(row => row.season).map(row => JSON.stringify([row.group,row.unit,row.day,row.amount])));
  const rows = parsed.filter(row => row.season || !datedKeys.has(JSON.stringify([row.group,row.unit,row.day,row.amount])));
  const referenceItems = [...new Set(items.map(item => cleanPriceText(item.text))
    .filter(text => /대인|소인|성인|어린이/.test(text) && !/요금 자료:\s*[\d,]+\s*\//.test(text)))];
  const groups=Map.groupBy(rows,row=>JSON.stringify([row.group,row.season]));
  if(!rows.length)return null;
  return <div className="space-y-5">{[...groups].map(([key, groupRows])=>{
    const { group, season } = groupRows[0];
    const days=[...new Set(groupRows.map(row=>row.day))];
    const units=[...new Set(groupRows.map(row=>row.unit))].sort((a,b)=>a.localeCompare(b,'ko',{numeric:true}));
    return <section key={key} className="rounded-2xl border border-[#E5E8EF] bg-white p-4 sm:p-5"><h3 className="mb-4 text-lg font-semibold text-[#182238]">{group}</h3>{season&&<p className="mb-3 text-xs text-[#526178]">{season} 시즌 참고 요금</p>}<div className="overflow-x-auto"><table className="w-full min-w-[235px] table-fixed border-collapse text-center text-sm leading-6"><caption className="sr-only">{group} 시간별·요일별 요금</caption><thead><tr className="bg-[#F5F6F8] text-[#637188]"><th scope="col" className="rounded-l-lg px-2 py-3 text-left whitespace-nowrap">이용시간</th>{days.map(day=><th key={day} scope="col" className="px-2 py-3 last:rounded-r-lg">{day}</th>)}</tr></thead><tbody>{units.map(unit=><tr key={unit} className="border-b border-[#E5E8EF] last:border-0"><th scope="row" className="px-2 py-3 text-left font-medium">{unit}</th>{days.map(day=>{
      const amounts=[...new Set(groupRows.filter(row=>row.unit===unit&&row.day===day).map(row=>row.amount))];
      return <td key={day} className="px-2 py-3 text-[#182238]">{amounts.length === 0 && <span className="text-slate-500">—</span>}{amounts.map(amount=><span key={amount} className="block whitespace-nowrap text-sm sm:text-[15px] font-semibold tabular-nums">{amount.toLocaleString()}원</span>)}</td>;
    })}</tr>)}</tbody></table></div></section>;
  })}{referenceItems.length>0&&<details className="text-xs leading-6 text-[#526178]"><summary className="cursor-pointer">요금 적용 조건 및 원문</summary>{referenceItems.map(text=><p key={text} className="mt-2 break-words">{text}</p>)}</details>}</div>;
}
