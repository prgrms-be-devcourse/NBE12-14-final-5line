import { infiniteQueryOptions, queryOptions } from '@tanstack/react-query';
import { getAdminNotificationUnreadStatus, getAdminNotifications, getAdminWorkCounts } from '../api/adminNotificationApi';

export const adminNotificationKey = (adminId: number) => ['admin', 'notifications', adminId] as const;
export const adminWorkCountsKey = ['admin', 'notifications', 'work-counts'] as const;

export function adminNotificationInboxQuery(adminId: number, unreadOnly: boolean) {
  return infiniteQueryOptions({
    queryKey: [...adminNotificationKey(adminId), unreadOnly ? 'unread' : 'all'],
    initialPageParam: null as number | null,
    queryFn: ({ pageParam, signal }) => getAdminNotifications(unreadOnly, pageParam, signal),
    getNextPageParam: page => page.nextBeforeId,
    refetchOnMount: 'always',
  });
}

export function adminNotificationUnreadQuery(adminId: number) {
  return queryOptions({
    queryKey: [...adminNotificationKey(adminId), 'unread-status'],
    queryFn: ({ signal }) => getAdminNotificationUnreadStatus(signal),
    refetchOnWindowFocus: 'always',
  });
}

export const adminWorkCountsQuery = queryOptions({
  queryKey: adminWorkCountsKey,
  queryFn: ({ signal }) => getAdminWorkCounts(signal),
  refetchOnWindowFocus: 'always',
});
