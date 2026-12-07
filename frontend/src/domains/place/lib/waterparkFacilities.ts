export type WaterparkFacility = {
  name: string;
  environment?: '실내' | '실외' | '실내·실외';
  kind?: string;
  height?: string;
  capacity?: string;
  operation?: string;
  note?: string;
  source?: string;
};

const poolPattern = /수영|풀|슬라이드|스파|노천탕|급류|물놀이|바데/;
const otherFacilities = /선베드|카바나|샤워|의무실|식음료|수유|탈의|체온|놀이방|사우나/;

export function readWaterparkFacilities(records: { label: string; text: string; sourceUrl?: string }[]) {
  const matches = new Map<string, WaterparkFacility>();
  for (const item of records) {
    if (!/이용\s*가능\s*시설|어트랙션|물놀이\s*시설/.test(item.label)) continue;
    const sections = [...item.text.matchAll(/\[([^\]]+)\]\s*([^[]+)/g)];
    for (const [, label, text] of sections) {
      if (label.includes('부대시설')) continue;
      const environment = label.includes('실내') ? '실내' : label.includes('실외') ? '실외' : undefined;
      for (const raw of text.replaceAll('\\n', '\n').split(/[,\n]/)) {
        const name = raw.trim();
        if (!poolPattern.test(name) || otherFacilities.test(name) || name.length > 40) continue;
        const kind = name.includes('슬라이드') ? '슬라이드' : '물놀이 시설';
        matches.set(`${environment}:${name}`, { name, environment, kind, source: item.sourceUrl });
      }
    }
  }
  return [...matches.values()];
}

const oasis = 'https://www.clubdoasis.com/enjoy/oasis';
const palm = 'https://www.clubdoasis.com/enjoy/palm';
const shinhwa = 'https://shinhwaworld.com/waterparken.jhtml';
const cimer = 'https://www.p-city.com/front/cimer/facility?CATE=rest';
const sealala = 'https://www.sealala.com/sealala/waterpark/';
const shinhwaFacilities: WaterparkFacility[] = [
  { name: '빅컵', environment: '실내', kind: '슬라이드', source: shinhwa },
  { name: '익스트림 파이프', environment: '실내', kind: '슬라이드', source: shinhwa },
  { name: '키즈풀', environment: '실내', kind: '어린이 시설', source: 'https://www.shinhwaworld.com/waterparkinside/38042.jhtml' },
  { name: '웨이브 풀', environment: '실외', kind: '파도풀', source: 'https://www.shinhwaworld.com/waterparkoutside/38049.jhtml' },
  { name: '딥 블루 슬라이드 I·II', environment: '실외', kind: '슬라이드', source: 'https://www.shinhwaworld.com/waterparkoutside/38051.jhtml' },
  { name: '제주 어드벤처', environment: '실외', kind: '어린이 시설', source: 'https://www.shinhwaworld.com/waterparkoutside/38047.jhtml' },
];

const guides: Record<string, WaterparkFacility[]> = {
  '신화워터파크': shinhwaFacilities,
  '제주신화월드 신화워터파크': shinhwaFacilities,
  '클럽디 오아시스': [
    { name: '인피니티풀', environment: '실외', kind: '물놀이 시설', source: oasis },
    { name: '오아시스풀', environment: '실외', kind: '어린이 시설', source: oasis },
    { name: '아쿠아슬라이드', environment: '실외', kind: '슬라이드', source: oasis },
    { name: '액티비티 파도풀', environment: '실내', kind: '파도풀', source: palm },
    { name: '네비게이터', environment: '실내', kind: '슬라이드', source: palm },
    { name: '유수풀', environment: '실내·실외', kind: '유수풀', source: palm },
  ],
  '파라다이스시티 씨메르': [
    { name: '실내 슬라이드', environment: '실내', kind: '슬라이드', height: '130cm 이상', source: cimer },
    { name: '아쿠아 클럽', environment: '실내', kind: '물놀이 시설', source: cimer },
  ],
  '씨랄라 워터파크': [
    { name: '바데풀', environment: '실내', kind: '물놀이 시설', source: sealala },
    { name: '유수풀', environment: '실내', kind: '유수풀', source: sealala },
    { name: '스피드 슬라이드', environment: '실내', kind: '슬라이드', source: sealala },
    { name: '매트 슬라이드', environment: '실내', kind: '슬라이드', source: sealala },
  ],
};

export function getWaterparkFacilities(name: string | null, records: Parameters<typeof readWaterparkFacilities>[0]) {
  const published = name && Object.hasOwn(guides, name) ? guides[name] : [];
  const research = readWaterparkFacilities(records);
  return [...published, ...research.filter(item => !published.some(entry =>
    entry.name === item.name && (!item.environment || entry.environment === item.environment)))];
}
