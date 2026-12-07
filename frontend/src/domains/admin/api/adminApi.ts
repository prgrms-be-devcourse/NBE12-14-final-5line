import { apiClient } from '@/shared/lib/http/apiClient';
import { csrfHeader } from '@/domains/member/api/memberApi';
import type {
  AdminPlace, AdminPlaceDetail, AdminPlaceEditOptions, AdminPlaceFilters, AdminPlacePage, PlaceBasicChangeEvidence, PlaceDraftInput, PlaceDraftUpdateInput, PlaceVerificationInput,
} from '../types/adminPlace.type';

export type AdminSummary = { failedSocialUnlinks?: number; pendingReports: number; draftPlaces: number; publishedPlaces: number };

export async function getAdminSummary(signal?: AbortSignal): Promise<AdminSummary> {
  return (await apiClient.get<AdminSummary>('/api/v1/admin/dashboard', { signal })).data;
}

export async function getAdminPlaces(filters: AdminPlaceFilters, signal?: AbortSignal): Promise<AdminPlacePage> {
  const params = { status: filters.status ?? undefined, page: filters.page, size: 10, query: filters.query || undefined };
  return (await apiClient.get<AdminPlacePage>('/api/v1/admin/places', { params, signal })).data;
}

export async function getAdminPlaceDetail(placeId: number, signal?: AbortSignal): Promise<AdminPlaceDetail> {
  return (await apiClient.get<AdminPlaceDetail>(`/api/v1/admin/places/${placeId}`, { signal })).data;
}

export async function createPlaceDraft(input: PlaceDraftInput): Promise<AdminPlace> {
  return (await apiClient.post<AdminPlace>('/api/v1/admin/places', input,
    { headers: await csrfHeader() })).data;
}

export type SnorkelingCandidatePage = {
  items: { candidateId: string; facilityName: string; reviewStatus: string; recommendable: boolean; existingPlaceId: number | null }[];
  page: number; size: number; totalElements: number;
};
export async function getSnorkelingCandidates(page: number, signal?: AbortSignal): Promise<SnorkelingCandidatePage> {
  return (await apiClient.get<SnorkelingCandidatePage>('/api/v1/admin/place-candidates/snorkeling',
    { params: { page, size: 20 }, signal })).data;
}

export type AdminEvidence = {
  prices: { id: number; revision: string; ticketName: string | null; priceKind: string; priceBasis: string;
    amountKrw: number | null; freeOfCharge: boolean; sourceKind: string; sourceUrl: string | null;
    checkedAt: string | null; verifiedAt: string | null; validFrom: string | null;
    validUntil: string | null; status: 'VERIFIED' | 'NEEDS_REVIEW' | 'REJECTED' }[];
  facts: { id: number; revision: string; fieldKey: string; valueJson: string; sourceKind: string;
    sourceUrl: string | null; checkedAt: string | null; verifiedAt: string | null;
    validFrom: string | null; validUntil: string | null;
    status: 'VERIFIED' | 'NEEDS_REVIEW' | 'REJECTED' }[];
};
type EvidenceSourceInput = {
  sourceUrl: string; sourceKind: string; checkedAt: string; validFrom: string | null; validUntil: string | null;
};
export type PriceEvidenceUpdate = EvidenceSourceInput & { ticketName: string | null; amountKrw: number; freeOfCharge: boolean };
export type FactEvidenceUpdate = EvidenceSourceInput & { fieldKey: string; valueJson: string };
export type EvidenceUpdate =
  | { priceChange: { id: number; revision: string; update: PriceEvidenceUpdate } }
  | { factChange: { id: number; revision: string; update: FactEvidenceUpdate } };
export async function getAdminEvidence(placeId: number, signal?: AbortSignal): Promise<AdminEvidence> {
  return (await apiClient.get<AdminEvidence>(`/api/v1/admin/places/${placeId}/evidence`, { signal })).data;
}
export async function reviewAdminEvidence(placeId: number, kind: 'prices' | 'facts', id: number,
  status: 'VERIFIED' | 'NEEDS_REVIEW' | 'REJECTED', revision: string): Promise<void> {
  await apiClient.patch(`/api/v1/admin/places/${placeId}/${kind}/${id}/review`, { status, revision },
    { headers: await csrfHeader() });
}
export async function updateAdminPlace(placeId: number, input: {
  name: string; address: string; description: string; evidence?: PlaceBasicChangeEvidence;
}): Promise<AdminPlace> {
  return (await apiClient.patch<AdminPlace>(`/api/v1/admin/places/${placeId}`, input,
    { headers: await csrfHeader() })).data;
}
export async function changeAdminPlaceStatus(placeId: number, status: AdminPlace['status']): Promise<AdminPlace> {
  return (await apiClient.patch<AdminPlace>(`/api/v1/admin/places/${placeId}/visibility`, { status },
    { headers: await csrfHeader() })).data;
}

export async function createAdminPrice(placeId: number, input: Record<string, unknown>): Promise<void> {
  await apiClient.post(`/api/v1/admin/places/${placeId}/prices`, input, { headers: await csrfHeader() });
}
export async function createAdminFact(placeId: number, input: Record<string, unknown>): Promise<void> {
  await apiClient.post(`/api/v1/admin/places/${placeId}/facts`, input, { headers: await csrfHeader() });
}
export async function getAdminPlaceEditOptions(signal?: AbortSignal): Promise<AdminPlaceEditOptions> {
  return (await apiClient.get<AdminPlaceEditOptions>('/api/v1/admin/places/edit-options', { signal })).data;
}

export async function updatePlaceDraft(placeId: number, input: PlaceDraftUpdateInput): Promise<AdminPlaceDetail> {
  return (await apiClient.patch<AdminPlaceDetail>(`/api/v1/admin/places/${placeId}/draft`, input,
    { headers: await csrfHeader() })).data;
}

export async function changePlaceVisibility(placeId: number, visible: boolean): Promise<AdminPlace> {
  return changeAdminPlaceStatus(placeId, visible ? 'PUBLISHED' : 'HIDDEN');
}

export async function updatePlaceVerificationSource(placeId: number, sourceId: number, input: PlaceVerificationInput) {
  return (await apiClient.patch<AdminPlaceDetail>(`/api/v1/admin/places/${placeId}/sources/${sourceId}`, input,
    { headers: await csrfHeader() })).data;
}

export async function deletePlaceVerificationSource(placeId: number, sourceId: number) {
  return (await apiClient.delete<AdminPlaceDetail>(`/api/v1/admin/places/${placeId}/sources/${sourceId}`,
    { headers: await csrfHeader() })).data;
}

export async function updateAdminFact(placeId:number,factId:number,input:FactEvidenceUpdate):Promise<void> {
  await apiClient.patch(`/api/v1/admin/places/${placeId}/facts/${factId}`,input,{headers:await csrfHeader()});
}
export async function updateAdminPrice(placeId:number,priceId:number,input:PriceEvidenceUpdate):Promise<void> {
  await apiClient.patch(`/api/v1/admin/places/${placeId}/prices/${priceId}`,input,{headers:await csrfHeader()});
}
