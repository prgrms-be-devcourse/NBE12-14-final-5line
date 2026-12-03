/* Lucian UX/UI Prompt #178 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#178 */
'use client';
import {X} from 'lucide-react';
import {usePathname} from 'next/navigation';
import './ComparisonBar.css';
import Link from 'next/link';
import {createContext,useContext,useEffect,useState,type ReactNode} from 'react';
import {normalizeSport,sports,type Picked} from './selection';
const Context=createContext<{items:Picked[];toggle:(p:Picked)=>void}|null>(null);
export function CompareProvider({children}:{children:ReactNode}){
  const [items,set]=useState<Picked[]>([]),[ready,init]=useState(false),[message,say]=useState('');
  useEffect(() => {
    // Session storage is only available after hydration.
    let active = true;
    queueMicrotask(() => {
      if (!active) return;
      try {
        const saved = JSON.parse(sessionStorage.getItem('outpick-comparison') ?? '[]');
        if (Array.isArray(saved) && saved.length <= 3 && saved.every(place =>
          place && typeof place.name === 'string' && Number.isSafeInteger(place.id) &&
          place.id > 0 && sports.includes(place.sport) && place.sport === saved[0].sport
        ) && new Set(saved.map(place => place.id)).size === saved.length) {
          set(saved);
        }
      } catch {
        // The comparison still works when browser storage is unavailable.
      }
      init(true);
    });
    return () => { active = false; };
  }, []);
  useEffect(()=>{if(ready)try{sessionStorage.setItem('outpick-comparison',JSON.stringify(items))}catch{}},[items,ready]);
  function toggle(p:Picked){say('');if(items.some(x=>x.id===p.id))set(items.filter(x=>x.id!==p.id));else if(items.length&&items[0].sport!==p.sport)say('같은 종목끼리 비교할 수 있어요. 다른 종목은 초기화 후 선택하세요.');else if(items.length===3)say('최대 3곳까지 비교할 수 있어요. 교체할 장소를 먼저 해제하세요.');else set([...items,p])}
  const pathname=usePathname();
  return <Context.Provider value={{items,toggle}}>
    {children}
    {items.length>0 && pathname?.replace(/\/$/,'')!=='/compare' && <aside aria-label="선택한 비교 장소" className={'outpick-compare-bar cmp-dock'}>
      <div className="cmp-inner">
        <p className="cmp-summary">{items[0].sport} 비교 <span aria-live="polite" className="cmp-count">{items.length}/3</span></p>
        <div className="cmp-chips">{items.map(p=><button type="button" key={p.id} className="cmp-chip" title={p.name} aria-label={p.name+' 비교 해제'} onClick={()=>toggle(p)}><span>{p.name}</span><X size={15} aria-hidden="true"/></button>)}</div>
        <div className="cmp-actions"><button type="button" className="cmp-reset" onClick={()=>{set([]);say('')}}>전체 해제</button>
          {items.length>=2?<Link className="cmp-primary" href={'/compare/?ids='+items.map(p=>p.id).join(',')+'&sport='+encodeURIComponent(items[0].sport)}>{items.length}곳 비교하기</Link>:<span className="cmp-hint">1곳 더 선택</span>}
        </div>
      </div>
      {message&&<p role="status" className="cmp-message">{message}</p>}
    </aside>}
  </Context.Provider>
}
export function CompareButton({id,name,activities}:{id:number;name:string|null;activities:string[]}){const ctx=useContext(Context);if(!ctx)return null;const kinds=[...new Set(activities.map(normalizeSport).filter(s=>sports.includes(s)))];return <>{kinds.map(sport=>{const selected=ctx.items.some(x=>x.id===id&&x.sport===sport);return <button type="button" className="rounded-full border border-slate-200 bg-white px-2.5 py-2 text-xs font-semibold text-[#5147ff]" key={sport} aria-pressed={selected} onClick={()=>ctx.toggle({id,name:name??'장소',sport})}>{kinds.length>1?sport+' ':''}{selected?'비교 해제':'＋ 비교'}</button>})}</>}
