import { apiClient } from '@/shared/lib/http/apiClient';
import { csrfHeader } from '@/domains/member/api/memberApi';
export const reportCategories = { PRICE:'요금', HOURS:'운영시간·휴무일', LOCATION:'주소·위치', CLOSED:'폐업·운영 중단', FACILITIES:'편의시설', SAFETY:'안전·출입 제한', OTHER:'기타' };
export const reportStatuses = { PENDING:'접수', IN_REVIEW:'검토 중', RESOLVED:'처리 완료', REJECTED:'반려' };
export type ReportStatus = keyof typeof reportStatuses;
export type PlaceReport = { id:number; placeId:number; placeName:string; category:keyof typeof reportCategories; description:string; sourceUrl:string|null; status:ReportStatus; responseMemo:string|null; createdAt:string; processedAt:string|null };
export type ReportPage = { items:PlaceReport[]; total:number; page:number; size:number };
export async function submitPlaceReport(placeId:number, category:keyof typeof reportCategories, description:string, sourceUrl:string) {
  await apiClient.post(`/api/v1/places/${placeId}/reports`,{category,description,sourceUrl},{headers:await csrfHeader()});
}
export async function loadPlaceReports(admin:boolean,status:string,page:number):Promise<ReportPage> {
  const {data}=await apiClient.get<ReportPage>(admin?'/api/v1/admin/place-reports':'/api/v1/members/me/place-reports',{params:{page,...(admin&&status?{status}:{})}});
  return data;
}
export async function processPlaceReport(id:number,status:ReportStatus,memo:string) {
  await apiClient.patch(`/api/v1/admin/place-reports/${id}`,{status,memo},{headers:await csrfHeader()});
}
