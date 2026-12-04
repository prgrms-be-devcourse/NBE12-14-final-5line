'use client';
import { useQuery } from '@tanstack/react-query';
import { apiClient } from '@/shared/lib/http/apiClient';

type Summary = { connections: number; active: number; views: { today: number; total: number };
  places: { active: number; place: { placeId: number; name: string; today: number; total: number } }[] };
export default function AdminPresence() {
  const { data, isError } = useQuery({ queryKey: ['admin','presence'], retry: false, refetchInterval: 10000,
    queryFn: async ({signal}) => (await apiClient.get<Summary>('/api/v1/admin/presence',{signal})).data });
  return <section className="my-6 border-y border-slate-200 py-4" aria-label="실시간 접속 통계">
    <h2 className="font-bold">실시간 접속 통계</h2>
    {isError ? <p>접속 통계를 불러오지 못했어요.</p> : !data ? <p>불러오는 중…</p> : <>
      <p className="my-2 text-sm">활성 브라우저 {data.active}개 · 연결 {data.connections}개 · 오늘 조회 {data.views.today}회 · 누적 {data.views.total}회</p>
      {!!data.places.length && <table className="w-full text-left text-sm"><thead><tr>{['현재 많이 보는 장소','브라우저','오늘 조회','누적 조회'].map(h=><th key={h}>{h}</th>)}</tr></thead>
        <tbody>{data.places.map(({place,active})=><tr key={place.placeId}><th scope="row">{place.name}</th><td>{active}</td><td>{place.today}</td><td>{place.total}</td></tr>)}</tbody></table>}
    </>}
  </section>;
}
