import { apiClient } from '@/shared/lib/http/apiClient';
import { csrfHeader } from '@/domains/member/api/memberApi';
import type { PlaceSummary } from '@/domains/place/types/placeApi.type';
export type Interests={availableCategories:{id:number;name:string}[];categoryIds:number[]};
export type RecommendedPlace=PlaceSummary&{categoryId:number;category:string;recommendationType:'PERSONALIZED'|'POPULAR'|'POPULAR_FALLBACK';reasons:string[];distanceKm:number|null;score:number};
export async function getInterests(){return (await apiClient.get<Interests>('/api/v1/members/me/interests')).data;}
export async function saveInterests(categoryIds:number[]){return (await apiClient.put<Interests>('/api/v1/members/me/interests',{categoryIds},{headers:await csrfHeader()})).data;}
export async function getRecommendations(params:{latitude?:number;longitude?:number;categoryId?:number;limit?:number},signal?:AbortSignal){return (await apiClient.get<{items:RecommendedPlace[];hasInterests:boolean;personalized:boolean;ratingAvailable:boolean}>('/api/v1/places/recommendations',{params,signal})).data;}
