import type { SkiFeeGuide } from './skiFeeGuides';

export default function SkiFeeTables({ guide }: { guide: SkiFeeGuide }) {
  return <div className="space-y-4">
    {guide.tables && <>
      <p className="text-xs leading-5 text-slate-600">
        {guide.season ? `${guide.season} 공식 요금표` : '리조트 공식 게시 요금 · 적용일은 원문에서 확인해 주세요'}
      </p>
      {guide.tables.map(table => <div className="overflow-x-auto" key={table.title}>
        <table className="w-full text-sm">
          <caption className="pb-2 text-left text-sm font-semibold text-slate-900">{table.title}</caption>
          <thead className="bg-slate-50 text-xs text-slate-700"><tr>
            <th scope="col" className="min-w-20 px-2 py-2 text-left">구분</th>
            {table.columns.map(column => <th scope="col" key={column} className="px-2 py-2 text-right">{column}</th>)}
          </tr></thead>
          <tbody>{table.rows.map(([label, ...amounts]) => <tr className="border-b border-slate-100 last:border-0" key={label}>
            <th scope="row" className="break-keep px-2 py-2.5 text-left font-medium text-slate-900">{label}</th>
            {amounts.map((amount, index) => <td key={table.columns[index]} className="whitespace-nowrap px-2 py-2.5 text-right font-semibold tabular-nums">
              {amount.toLocaleString('ko-KR')}원
            </td>)}
          </tr>)}</tbody>
        </table>
      </div>)}
    </>}
    {guide.note && <p className="text-xs leading-5 text-slate-600">{guide.note}</p>}
    <div className="flex flex-wrap gap-x-4 gap-y-2">
      {guide.sources.map(source => <a key={source.url} href={source.url} target="_blank" rel="noopener noreferrer"
        className="inline-flex min-h-11 items-center text-sm font-semibold text-indigo-700 underline underline-offset-2">{source.label} 공식 안내 ↗</a>)}
    </div>
  </div>;
}
