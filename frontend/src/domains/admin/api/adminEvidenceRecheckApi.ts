import { csrfHeader } from '@/domains/member/api/memberApi';
import { apiClient } from '@/shared/lib/http/apiClient';

export const adminEvidenceRechecksKey = ['admin', 'evidence-rechecks'] as const;
const path = '/api/v1/admin/evidence-rechecks';

export type Recheck = {
  task: {
    id: number; placeId: number; placeName: string | null; homepage?: string | null; kind: 'PRICE' | 'FACT' | 'OPERATING';
    entityId: number; fieldKey: string | null; label: string | null; checkedAt: string | null;
    reviewDueAt: string | null; validUntil: string | null;
    previousValue: string | null;
    priceConditions: {
      ageBand: string | null; dayType: string | null; seasonLabel: string | null;
      durationMinutes: number | null; useCount: number | null; passengerCount: number | null;
      priceUnit: string | null; equipmentType: string | null;
    } | null;
  };
  reason: string;
};

export async function getEvidenceRechecks(id: number | undefined, beforeId: number | undefined, signal: AbortSignal) {
  return (await apiClient.get<{ items: Recheck[]; nextBeforeId: number | null }>(path, {
    params: { id, beforeId }, signal,
  })).data;
}

export async function completeLegacyRecheck(id: number) {
  await apiClient.patch(`${path}/${id}/legacy-completion`, undefined, { headers: await csrfHeader() });
}
