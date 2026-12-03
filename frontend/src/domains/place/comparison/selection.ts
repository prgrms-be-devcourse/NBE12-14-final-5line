export const sports = ['스키','워터파크','루지','레일바이크','중력레이싱','아이스스케이팅','눈썰매','해수욕장'];
export const normalizeSport = (s:string) => s.replace(/\s+/g,'');
export function parseIds(raw:string|null) {
  const parts=raw?.split(',') ?? [];
  if(parts.length<2 || parts.length>3 || parts.some(p=>!/^\d+$/.test(p)||String(Number(p))!==p||!Number.isSafeInteger(Number(p))||Number(p)<1)||new Set(parts).size!==parts.length)return [];
  return parts.map(Number);
}
export type Picked={id:number;name:string;sport:string};
