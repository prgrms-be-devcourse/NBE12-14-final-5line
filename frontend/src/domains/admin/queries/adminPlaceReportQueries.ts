import { queryOptions } from '@tanstack/react-query';
import type { PlaceReport } from '@/domains/place/api/placeReportApi';
import { getAdminPlaceReport, getAdminPlaceReports } from '../api/adminPlaceReportApi';

export const adminPlaceReportsKey = ['admin', 'place-reports'] as const;
export const adminPlaceReportListKey = [...adminPlaceReportsKey, 'list'] as const;

export function adminPlaceReportListQuery(page: number, status: PlaceReport['status'] | '') {
  return queryOptions({
    queryKey: [...adminPlaceReportListKey, page, status],
    queryFn: ({ signal }) => getAdminPlaceReports(page, status, signal),
  });
}

export function adminPlaceReportDetailQuery(id: number) {
  return queryOptions({
    queryKey: [...adminPlaceReportsKey, 'detail', id],
    queryFn: ({ signal }) => getAdminPlaceReport(id, signal),
  });
}
