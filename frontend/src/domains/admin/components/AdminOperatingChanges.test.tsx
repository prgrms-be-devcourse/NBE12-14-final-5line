// @vitest-environment jsdom

import '../../../../tests/setup-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ReadonlyURLSearchParams, useSearchParams } from 'next/navigation';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { http, HttpResponse } from 'msw';
import { server } from '../../../../tests/mocks/server';
import { createQueryClient } from '@/shared/lib/query/queryClient';
import { getOperatingChanges, resolveOperatingChange } from '../api/adminOperatingChangeApi';
import AdminOperatingChanges from './AdminOperatingChanges';
import AdminOperatingChangesPage from '@/app/(service)/(account)/admin/operating-changes/page';

vi.mock('../api/adminOperatingChangeApi');
vi.mock('next/navigation', async importOriginal => ({
  ...await importOriginal<typeof import('next/navigation')>(),
  useSearchParams: vi.fn(),
}));

describe('운영 정보 검수 화면', () => {
  beforeEach(() => server.use(http.get('https://api.outpick.test/api/v1/admin/notifications/work-counts', () =>
    HttpResponse.json({ operatingReviewPlaces: 3, evidenceRecheckItems: 4, placeReports: 0 }))));

  it('재확인 알림이 지정한 항목에서 두 만료 사유와 정확한 편집 위치를 보여 준다', async () => {
    vi.mocked(useSearchParams).mockReturnValue(new ReadonlyURLSearchParams('recheckId=27'));
    server.use(http.get('https://api.outpick.test/api/v1/admin/evidence-rechecks', ({ request }) => {
      expect(new URL(request.url).searchParams.get('id')).toBe('27');
      return HttpResponse.json({ items: [{
        task: { id: 27, placeId: 7, placeName: '스키장', homepage: 'https://example.com/ski', kind: 'PRICE', entityId: 31, label: '성인권',
          validUntil: '2026-12-05', reviewDueAt: '2026-12-06T10:30:00' },
        reason: '적용 기간 종료 · 재확인 기한 경과',
      }], nextBeforeId: null });
    }));
    render(<QueryClientProvider client={createQueryClient()}><AdminOperatingChangesPage /></QueryClientProvider>);
    const tabs = within(await screen.findByRole('navigation', { name: '운영 정보 검수 메뉴' }));
    expect((await tabs.findByRole('link', { name: /재확인 목록.*4개/, current: 'page' })).getAttribute('href'))
      .toMatch(/^\/admin\/operating-changes\/?\?rechecks=1$/);
    expect(tabs.getByRole('link', { name: /변경 감지.*3곳/ }).getAttribute('aria-current')).toBeNull();
    expect(await screen.findByText('적용 기간 종료 · 재확인 기한 경과')).toBeTruthy();
    const homepage = screen.getByRole('link', { name: /스키장 공식 홈페이지/ });
    expect(homepage.getAttribute('href')).toBe('https://example.com/ski');
    expect(homepage.getAttribute('target')).toBe('_blank');
    expect(screen.getByRole('link', { name: '이 항목 검수하기' }).getAttribute('href'))
      .toMatch(/^\/admin\/places\/detail\/?\?id=7#review-price-31$/);
  });

  it('같은 장소의 만료 요금을 한 카드에서 조건과 이전 금액으로 구분한다', async () => {
    vi.mocked(useSearchParams).mockReturnValue(new ReadonlyURLSearchParams('rechecks=1'));
    const rates = [
      { dayType: 'WEEKDAY', ageBand: 'ADULT', amount: 50000 },
      { dayType: 'WEEKDAY', ageBand: 'CHILD', amount: 40000 },
      { dayType: 'WEEKEND', ageBand: 'ADULT', amount: 55000 },
      { dayType: 'WEEKEND', ageBand: 'CHILD', amount: 45000 },
    ];
    server.use(http.get('https://api.outpick.test/api/v1/admin/evidence-rechecks', () => HttpResponse.json({
      items: rates.map(({ dayType, ageBand, amount }, index) => ({
        task: { id: index + 1, placeId: 7, placeName: '비발디파크 오션월드', kind: 'PRICE', entityId: index + 31,
          label: '종일권 · 실내 락커', priceConditions: { ageBand, dayType },
          previousValue: `${amount}원`, checkedAt: '2026-12-02T00:00:00', validUntil: '2026-12-04' },
        reason: '적용 기간 종료',
      })), nextBeforeId: null,
    })));
    render(<QueryClientProvider client={createQueryClient()}><AdminOperatingChangesPage /></QueryClientProvider>);

    const card = within(await screen.findByRole('article', { name: '비발디파크 오션월드' }));
    expect(card.queryByRole('link', { name: /공식 홈페이지/ })).toBeNull();
    expect(await screen.findByText('검수 대기 4개')).toBeTruthy();
    expect(card.getByText('재확인 4건')).toBeTruthy();
    expect(screen.getAllByRole('article')).toHaveLength(1);
    const rows = card.getAllByRole('listitem').map(item => item.textContent);
    expect(rows).toEqual([
      expect.stringMatching(/평일 · 성인.*이전 요금 50,000원/),
      expect.stringMatching(/평일 · 소인.*이전 요금 40,000원/),
      expect.stringMatching(/주말 · 성인.*이전 요금 55,000원/),
      expect.stringMatching(/주말 · 소인.*이전 요금 45,000원/),
    ]);
  });

  it('같은 장소의 항목을 한 카드에 표시하고 반려한 항목만 목록에서 제거한다', async () => {
    const sources = {
      previousSourceUrl: 'https://example.com/previous', newSourceUrl: 'https://example.com/next',
      detectedAt: '2026-11-26T10:00:00',
    };
    const hours = { candidateId: 2, field: 'operatingHours', previousValue: '09:00', newValue: '10:00', ...sources };
    const fee = { candidateId: 1, field: 'feeInfo', previousValue: null, newValue: '65,000원', ...sources };
    const place = { placeId: 2, placeName: '테스트 시설', homepage: 'https://example.com/facility' };
    vi.mocked(getOperatingChanges).mockResolvedValueOnce({
      items: [{ ...place, candidates: [hours, fee] }],
      page: 0, size: 20, totalElements: 1, dailyReview: { approvedFields: 3, reviewedPlaces: 3 },
    }).mockResolvedValue({ items: [{ ...place, candidates: [hours] }], page: 0, size: 20, totalElements: 1 });
    vi.mocked(resolveOperatingChange).mockResolvedValue(undefined);
    const user = userEvent.setup();
    render(<QueryClientProvider client={createQueryClient()}><AdminOperatingChanges /></QueryClientProvider>);

    const card = within(await screen.findByRole('article', { name: '테스트 시설' }));
    expect(card.getByRole('link', { name: /테스트 시설 공식 홈페이지/ }).getAttribute('href'))
      .toBe('https://example.com/facility');
    expect(card.getByText('변경 2건')).toBeTruthy();
    expect(screen.queryByText(/오늘 내가 승인한 장소/)).toBeNull();
    expect(card.getByRole('region', { name: '이용시간' })).toBeTruthy();
    const feeReview = within(card.getByRole('region', { name: '이용요금' }));
    expect(feeReview.getByText('65,000원')).toBeTruthy();
    expect(feeReview.getByText('—')).toBeTruthy();
    const reject = feeReview.getByRole<HTMLButtonElement>('button', { name: '반려' });
    expect(reject.disabled).toBe(true);
    await user.type(feeReview.getByRole('textbox', { name: /검수 의견/ }), '공식 안내와 다름');
    await user.click(reject);

    expect(resolveOperatingChange).toHaveBeenCalledWith(expect.objectContaining({
      candidateId: 1, decision: 'REJECTED', reason: '공식 안내와 다름',
    }), expect.anything());
    expect(await card.findByText('변경 1건')).toBeTruthy();
    expect(card.queryByRole('region', { name: '이용요금' })).toBeNull();
    expect(card.getByRole('region', { name: '이용시간' })).toBeTruthy();
  });

  it('알림의 대상 장소에 대기 후보가 없으면 안내와 전체 검수 목록을 표시한다', async () => {
    vi.mocked(useSearchParams).mockReturnValue(new ReadonlyURLSearchParams('placeId=7'));
    const pending = {
      candidateId: 3, field: 'operatingHours', previousValue: '09:00', newValue: '10:00',
      previousSourceUrl: 'https://example.com/previous', newSourceUrl: 'https://example.com/next',
      detectedAt: '2026-12-02T10:00:00',
    };
    vi.mocked(getOperatingChanges).mockImplementation(async (page, _signal, placeId) => placeId
      ? { items: [], page, size: 20, totalElements: 0 }
      : { items: [{ placeId: 8, placeName: '다른 검수 장소', candidates: [pending] }], page, size: 20, totalElements: 1 });
    render(<QueryClientProvider client={createQueryClient()}><AdminOperatingChangesPage /></QueryClientProvider>);

    const tabs = within(await screen.findByRole('navigation', { name: '운영 정보 검수 메뉴' }));
    expect(await tabs.findByRole('link', { name: /변경 감지.*3곳/, current: 'page' })).toBeTruthy();
    expect(await screen.findByText(/이 장소에 현재 검수할 후보가 없어요/)).toBeTruthy();
    expect(await screen.findByRole('article', { name: '다른 검수 장소' })).toBeTruthy();
    expect(screen.queryByRole('link', { name: /공식 홈페이지/ })).toBeNull();
    expect(getOperatingChanges).toHaveBeenCalledWith(0, expect.any(AbortSignal), 7);
  });
});
