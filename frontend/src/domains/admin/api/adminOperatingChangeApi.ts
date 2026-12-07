import { csrfHeader } from '@/domains/member/api/memberApi';
import { apiClient } from '@/shared/lib/http/apiClient';

export type OperatingChange = {
  candidateId: number;
  field: string;
  previousValue: string | null;
  newValue: string;
  previousSourceUrl: string;
  newSourceUrl: string;
  detectedAt: string;
};

type OperatingChangeGroup = { placeId: number; placeName: string | null; homepage?: string | null; candidates: OperatingChange[] };
type OperatingChangePage = { items: OperatingChangeGroup[]; page: number; size: number; totalElements: number; dailyReview?: { approvedFields: number; reviewedPlaces: number } };

export type OperatingChangeResolution = {
  candidateId: number;
  placeId: number;
  decision: 'APPROVED' | 'REJECTED';
  reason: string;
  officialSourceUrl?: string;
  checkedAt?: string;
  officialEvidenceConfirmed?: boolean;
};

const path = '/api/v1/admin/place-operating-changes';

export async function getOperatingChanges(page: number, signal: AbortSignal, placeId?: number) {
  const { data } = await apiClient.get<OperatingChangePage>(path, { params: { page, size: 20, placeId }, signal });
  return data;
}

export async function resolveOperatingChange(input: OperatingChangeResolution) {
  const { candidateId, decision, reason, officialSourceUrl, checkedAt, officialEvidenceConfirmed } = input;
  await apiClient.patch(`${path}/${candidateId}/resolution`, { decision, reason, officialSourceUrl, checkedAt, officialEvidenceConfirmed }, { headers: await csrfHeader() });
}
