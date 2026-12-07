// @vitest-environment jsdom

import '../../../../../../tests/setup-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { ReadonlyURLSearchParams, useSearchParams } from 'next/navigation';
import { expect, it, vi } from 'vitest';
import { server } from '../../../../../../tests/mocks/server';
import AdminPlaceReports from './AdminPlaceReports';

vi.mock('next/navigation', async importOriginal => ({
  ...await importOriginal<typeof import('next/navigation')>(),
  useSearchParams: vi.fn(),
}));

it('서버가 반환한 두 번째 페이지를 표시하고 상세 링크에 필터와 페이지를 유지한다', async () => {
  vi.mocked(useSearchParams).mockReturnValue(new ReadonlyURLSearchParams('page=1&status=APPROVED'));
  server.use(http.get('https://api.outpick.test/api/v1/admin/place-reports', ({ request }) => {
    const params = new URL(request.url).searchParams;
    expect(params.get('page')).toBe('1');
    expect(params.get('status')).toBe('APPROVED');
    return HttpResponse.json({
      page: 1,
      size: 20,
      totalElements: 21,
      items: [{
        id: 21, placeId: 4, placeName: '눈마루 리조트', reason: '주소 오류',
        status: 'APPROVED', resolutionReason: '주소 반영', createdAt: '2026-11-30T10:00:00',
      }],
    });
  }));

  render(<QueryClientProvider client={new QueryClient()}><AdminPlaceReports /></QueryClientProvider>);

  const table = within(await screen.findByRole('table', { name: '오류 제보 목록' }));
  expect(table.getByRole('columnheader', { name: '처리 상태' })).toBeTruthy();
  expect(table.getByRole('cell', { name: '반영' })).toBeTruthy();
  expect(table.getByRole('link', { name: '눈마루 리조트 제보 상세 보기' }).getAttribute('href'))
    .toMatch(/^\/admin\/place-reports\/?\?page=1&status=APPROVED&id=21$/);
  const pagination = within(screen.getByRole('navigation', { name: '제보 목록 페이지' }));
  expect(pagination.getByRole('link', { name: '이전' }).getAttribute('href'))
    .toMatch(/^\/admin\/place-reports\/?\?page=0&status=APPROVED$/);
  expect(pagination.queryByRole('link', { name: '다음' })).toBeNull();
});

it('공개 장소의 이름 변경 제보를 승인하면 출처와 확인일을 보내고 반려 입력에는 요구하지 않는다', async () => {
  vi.mocked(useSearchParams).mockReturnValue(new ReadonlyURLSearchParams('id=21'));
  const endpoint = 'https://api.outpick.test/api/v1/admin/place-reports/21';
  const report = { id: 21, placeId: 4, placeName: '이전 이름', reason: '장소명 오류',
    status: 'PENDING', resolutionReason: null, createdAt: '2026-11-30T10:00:00' };
  const save = vi.fn();
  server.use(
    http.get(endpoint, () => HttpResponse.json({ report, address: '주소', description: null,
      processorId: null, placePublishStatus: 'PUBLISHED' })),
    http.get('https://api.outpick.test/api/v1/auth/csrf',
      () => HttpResponse.json({ token: 'test-token', headerName: 'X-CSRF-TOKEN' })),
    http.patch(`${endpoint}/resolution`, async ({ request }) => {
      save(await request.json());
      return HttpResponse.json({ ...report, status: 'APPROVED' });
    })
  );
  const user = userEvent.setup();
  render(<QueryClientProvider client={new QueryClient()}><AdminPlaceReports /></QueryClientProvider>);
  const name = await screen.findByLabelText('장소명');
  await user.clear(name);
  await user.type(name, '새 이름');
  await user.click(screen.getByRole('radio', { name: '반려' }));
  expect(screen.queryByLabelText('공식 출처 URL')).toBeNull();
  await user.click(screen.getByRole('radio', { name: '반영' }));
  await user.type(screen.getByLabelText('처리 사유'), '공식 안내 확인');
  await user.type(screen.getByLabelText('공식 출처 URL'), 'https://example.org/guide');
  fireEvent.change(screen.getByLabelText('출처 확인일'), { target: { value: '2026-11-24' } });
  await user.click(screen.getByRole('button', { name: '반영 확정' }));
  await waitFor(() => expect(save).toHaveBeenCalledWith({
    result: 'APPROVED', reason: '공식 안내 확인', changes: { name: '새 이름' },
    evidence: { url: 'https://example.org/guide', verifiedOn: '2026-11-24' },
  }));
});

it.each([
  { kind: '요금', field: '금액(원)', value: '15000', selection: '31', change: 'priceChange',
    input: { ticketName: '성인 입장권', amountKrw: 15000, freeOfCharge: false } },
  { kind: '운영·상세 정보', field: '이용 시간', value: '10:00~18:00', selection: '32', change: 'factChange',
    input: { fieldKey: 'operatingHours', valueJson: JSON.stringify('10:00~18:00') } },
])('$kind 제보를 기존 항목 수정과 함께 한 요청으로 반영한다', async ({ kind, field, value, selection, change, input }) => {
  vi.mocked(useSearchParams).mockReturnValue(new ReadonlyURLSearchParams('id=21'));
  const api = 'https://api.outpick.test/api/v1';
  const endpoint = `${api}/admin/place-reports/21`;
  const report = { id: 21, placeId: 4, placeName: '장소', reason: '정보가 달라요',
    status: 'PENDING', resolutionReason: null, createdAt: '2026-11-22T10:00:00' };
  const record = { revision: 'report-evidence-revision', sourceKind: 'OFFICIAL_WEBSITE',
    sourceUrl: 'https://example.org/guide', checkedAt: '2026-11-22T10:00:00',
    verifiedAt: null, validFrom: null, validUntil: null, status: 'NEEDS_REVIEW' };
  const save = vi.fn();
  server.use(
    http.get(endpoint, () => HttpResponse.json({ report, address: null, description: null,
      processorId: null, placePublishStatus: 'PUBLISHED' })),
    http.get(`${api}/admin/places/4/evidence`, () => HttpResponse.json({
      prices: [{ ...record, id: 31, priceKind: 'ADMISSION', priceBasis: 'NORMAL',
        ticketName: '성인 입장권', amountKrw: 12000, freeOfCharge: false }],
      facts: [{ ...record, id: 32, fieldKey: 'operatingHours', valueJson: JSON.stringify('09:00~18:00') }],
    })),
    http.get(`${api}/auth/csrf`, () => HttpResponse.json({ token: 'test-token', headerName: 'X-CSRF-TOKEN' })),
    http.patch(`${endpoint}/resolution`, async ({ request }) => {
      save(await request.json());
      return HttpResponse.json({ ...report, status: 'APPROVED' });
    })
  );
  const user = userEvent.setup();
  render(<QueryClientProvider client={new QueryClient()}><AdminPlaceReports /></QueryClientProvider>);
  await user.selectOptions(await screen.findByLabelText('반영할 정보'), kind);
  await user.selectOptions(await screen.findByLabelText('기존 항목'), selection);
  expect(screen.getByLabelText<HTMLInputElement>('확인 시각').value).toBe('');
  fireEvent.change(screen.getByLabelText(field), { target: { value } });
  fireEvent.change(screen.getByLabelText('확인 시각'), { target: { value: '2026-11-24T09:00' } });
  await user.type(screen.getByLabelText('처리 사유'), '공식 안내 확인');
  await user.click(screen.getByRole('button', { name: '반영 확정' }));
  await waitFor(() => expect(save).toHaveBeenCalledWith({
    result: 'APPROVED', reason: '공식 안내 확인',
    [change]: {
      id: Number(selection), revision: record.revision,
      update: { ...input, sourceKind: record.sourceKind, sourceUrl: record.sourceUrl,
        checkedAt: '2026-11-24T09:00', validFrom: null, validUntil: null },
    },
  }));
  expect(save).toHaveBeenCalledTimes(1);
});
