// @vitest-environment jsdom
import '../../../../tests/setup-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';
import Comparison from './Comparison';

const calls = vi.hoisted(() => ({ detail: vi.fn(), get: vi.fn() }));
vi.mock('next/navigation', () => ({
  useSearchParams: () => new URLSearchParams({ ids: '1,2,3', sport: '루지', date: '2026-12-03' }),
}));
vi.mock('../api/placeApi', () => ({ getPlaceDetail: calls.detail, seasonLabel: (s: string) => s }));
vi.mock('@/shared/lib/http/apiClient', () => ({ apiClient: { get: calls.get } }));
afterEach(cleanup);

it('같은 날짜는 세 상세 응답을 재사용하고 날짜 변경 시 해당 날짜의 검증 요금만 조회한다', async () => {
  calls.detail.mockImplementation(async (id: number) => ({
    id, name: '루지 ' + id, address: '서울특별시 중구', activities: [{ activityTypeName: '루지', seasons: [] }],
    verifiedDetails: { priceDate: '2026-12-03', prices: [{ amountKrw: 10000, ticketName: '1회' }], operating: {}, activityDetails: {} },
  }));
  calls.get.mockResolvedValue({ data: { prices: [{ amountKrw: 12000, ticketName: '1회' }] } });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(<QueryClientProvider client={client}><Comparison /></QueryClientProvider>);
  await waitFor(() => expect(screen.getAllByText('10,000원')).toHaveLength(3));
  expect(calls.detail).toHaveBeenCalledTimes(3);
  expect(calls.get).not.toHaveBeenCalled();
  fireEvent.change(screen.getByLabelText('방문일'), { target: { value: '2026-12-04' } });
  await waitFor(() => expect(screen.getAllByText('12,000원')).toHaveLength(3));
  expect(screen.queryByText('10,000원')).toBeNull();
  expect(calls.detail).toHaveBeenCalledTimes(3);
  expect(calls.get.mock.calls.map(([url, options]) => [url, options.params.visitDate]).sort()).toEqual(
    [1, 2, 3].map(id => ['/api/v1/places/' + id + '/verified-details', '2026-12-04'])
  );
  client.clear();
});
