/* Lucian UX/UI Prompt #008 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#008 */
'use client';

import { Check, Copy } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import './ShareComparisonButton.css';

export default function ShareComparisonButton({ date, ticket }: { date: string; ticket: string }) {
  const [copied, setCopied] = useState(false);
  const [fallback, setFallback] = useState('');
  const timer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  useEffect(() => () => clearTimeout(timer.current), []);

  async function copyLink() {
    const url = new URL(window.location.href);
    if (date) url.searchParams.set('date', date);
    else url.searchParams.delete('date');
    if (ticket) url.searchParams.set('ticket', ticket);
    else url.searchParams.delete('ticket');
    try {
      await navigator.clipboard.writeText(url.href);
      setFallback('');
      setCopied(true);
      clearTimeout(timer.current);
      timer.current = setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
      setFallback(url.href);
    }
  }

  return (
    <>
      <button type="button" className="comparison-share" data-copied={copied} onClick={copyLink}>
        <span className="comparison-share-icon" aria-hidden="true"><Copy size={15} /><Check size={15} /></span>
        {copied ? '복사됨' : '링크 공유'}
      </button>
      <span className="sr-only" role="status">{copied ? '비교 링크가 복사됐어요.' : ''}</span>
      {fallback && <label className="w-full flex-wrap text-sm">
        복사가 차단됐어요. 아래 링크를 직접 복사하세요.
        <input className="w-full rounded border border-slate-300 bg-white p-2" aria-label="비교 링크"
          readOnly value={fallback} onFocus={event => event.currentTarget.select()} />
      </label>}
    </>
  );
}
