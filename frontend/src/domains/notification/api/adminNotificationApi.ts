import { csrfHeader } from '@/domains/member/api/memberApi';
import { apiClient } from '@/shared/lib/http/apiClient';

const path = '/api/v1/admin/notifications';

export type AdminNotification = {
  notificationId: number;
  eventType: 'OPERATING_REVIEW' | 'PLACE_REPORT' | 'EVIDENCE_RECHECK';
  targetId: number;
  placeName: string | null;
  createdAt: string;
  readAt: string | null;
  recheckReason?: string | null;
};

export async function getAdminNotifications(unreadOnly: boolean, beforeId: number | null, signal: AbortSignal) {
  const { data } = await apiClient.get<{ items: AdminNotification[]; nextBeforeId: number | null }>(path, {
    params: { unreadOnly, beforeId }, signal,
  });
  return data;
}

export async function getAdminNotificationUnreadStatus(signal: AbortSignal) {
  const { data } = await apiClient.get<{ hasUnread: boolean }>(`${path}/unread-status`, { signal });
  return data.hasUnread;
}

export async function markAdminNotificationRead(id: number) {
  await apiClient.patch(`${path}/${id}/read`, undefined, { headers: await csrfHeader() });
}

export async function markAllAdminNotificationsRead() {
  await apiClient.patch(`${path}/read-all`, undefined, { headers: await csrfHeader() });
}

export type AdminWorkCounts = { operatingReviewPlaces: number; evidenceRecheckItems: number; placeReports: number };

export async function getAdminWorkCounts(signal: AbortSignal) {
  const { data } = await apiClient.get<AdminWorkCounts>(`${path}/work-counts`, { signal });
  return data;
}
