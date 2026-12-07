import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { getIndexablePlace, getIndexablePlaceIds } from './placeIndex';

describe('출시용 장소 데이터', () => {
  const api = vi.fn();
  beforeEach(() => {
    vi.stubEnv('NODE_ENV', 'production');
    vi.stubEnv('OUTPICK_PLACE_BUILD_API_URL', 'http://localhost:8080');
    vi.stubGlobal('fetch', api);
  });
  afterEach(() => { api.mockReset(); vi.unstubAllGlobals(); vi.unstubAllEnvs(); });

  it('API 설정이 빠지면 빌드를 중단한다', async () => {
    vi.stubEnv('OUTPICK_PLACE_BUILD_API_URL', '');
    await expect(getIndexablePlaceIds()).rejects.toThrow('OUTPICK_PLACE_BUILD_API_URL');
  });
  it('정상 응답의 공개 장소 0건과 조회 실패를 구분한다', async () => {
    api.mockResolvedValueOnce(Response.json({ items: [], hasNext: false }));
    await expect(getIndexablePlaceIds()).rejects.toThrow('0개');
    api.mockResolvedValueOnce(new Response(null, { status: 503 }));
    await expect(getIndexablePlaceIds()).rejects.toThrow('503');
  });
  it('다음 페이지 실패로 일부만 배포하지 않는다', async () => {
    api.mockResolvedValueOnce(Response.json({ items: [{ id: 3, name: '장소' }], hasNext: true }))
      .mockResolvedValueOnce(new Response(null, { status: 404 }));
    await expect(getIndexablePlaceIds()).rejects.toThrow('목록을 조회');
  });
  it('공개 목록과 상세가 다르면 실패한다', async () => {
    api.mockResolvedValueOnce(Response.json({ id: 12, name: '다른 장소' }));
    await expect(getIndexablePlace('3')).rejects.toThrow('일치하지');
  });
  it('여러 페이지를 읽고 기존 색인 정책을 적용한다', async () => {
    api.mockResolvedValueOnce(Response.json({ items: [{ id: 3, name: '장소' }], hasNext: true }))
      .mockResolvedValueOnce(Response.json({ items: [{ id: 4, name: '[데모]장소' }, { id: 1, name: '장소' }], hasNext: false }));
    await expect(getIndexablePlaceIds()).resolves.toEqual([1, 3]);
  });
});
