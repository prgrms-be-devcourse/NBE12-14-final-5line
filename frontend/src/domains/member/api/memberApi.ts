import { apiClient } from '@/shared/lib/http/apiClient';

export type SocialProvider = 'google' | 'kakao' | 'naver';
export type Member = { id: number; email: string | null; nickname: string; role?: string; socialProvider?: SocialProvider | null };
export type SignupInput = { email: string; password: string; nickname: string };
export type LoginInput = { email: string; password: string };
export type ResetConfirmInput = { token: string; newPassword: string; newPasswordConfirmation: string };

const authPath = '/api/v1/auth';
const memberPath = '/api/v1/members/me';

export async function csrfHeader(): Promise<Record<string, string>> {
  const { data } = await apiClient.get<{ token: string; headerName: string }>(`${authPath}/csrf`);
  return { [data.headerName]: data.token };
}

export async function signup(input: SignupInput): Promise<Member> {
  const { data } = await apiClient.post<Member>(`${authPath}/signup`, input, { headers: await csrfHeader() });
  return data;
}

export async function login(input: LoginInput): Promise<Member> {
  const { data } = await apiClient.post<Member>(`${authPath}/login`, input, { headers: await csrfHeader() });
  return data;
}

export async function currentMember(signal?: AbortSignal): Promise<Member | null> {
  const session = await apiClient.get<{ authenticated: boolean; canRefresh: boolean }>(`${authPath}/session`, { signal });
  if (!session.data.authenticated && !session.data.canRefresh) return null;
  const { data } = await apiClient.get<Member>(memberPath, { signal });
  return data;
}

export async function logout(): Promise<void> {
  await apiClient.post(`${authPath}/logout`, undefined, { headers: await csrfHeader() });
}

export async function requestPasswordReset(email: string): Promise<string> {
  const { data } = await apiClient.post<{ message: string }>(`${authPath}/password-reset/request`,
    { email }, { headers: await csrfHeader() });
  return data.message;
}

export async function validatePasswordReset(token: string): Promise<void> {
  await apiClient.post(`${authPath}/password-reset/validate`, { token }, { headers: await csrfHeader() });
}

export async function confirmPasswordReset(input: ResetConfirmInput): Promise<string> {
  const { data } = await apiClient.post<{ message: string }>(`${authPath}/password-reset/confirm`,
    input, { headers: await csrfHeader() });
  return data.message;
}

export async function getSocialProviders(signal?: AbortSignal): Promise<SocialProvider[]> {
  const { data } = await apiClient.get<SocialProvider[]>(`${authPath}/social/providers`, { signal });
  return data;
}

export function socialAuthorizationUrl(provider: SocialProvider, next: string | null): string {
  const query = next ? '?' + new URLSearchParams({ next }) : '';
  return apiClient.getUri({ url: `${authPath}/social/authorize/${provider}${query}` });
}

export async function socialWithdrawalUrl(): Promise<string> {
  const { data } = await apiClient.post<{ path: string }>(`${authPath}/social/withdraw`, undefined,
    { headers: await csrfHeader() });
  if (!/^\/api\/v1\/auth\/social\/authorize\/(google|kakao|naver)\?withdraw=[a-f0-9-]{36}$/.test(data.path)) {
    throw new Error('Invalid social withdrawal path');
  }
  return apiClient.getUri({ url: data.path });
}

export async function confirmSocialWithdrawal(): Promise<boolean> {
  const { data } = await apiClient.post<{ providerUnlinked: boolean }>(`${authPath}/social/withdraw/confirm`, undefined,
    { headers: await csrfHeader() });
  return data.providerUnlinked;
}

export async function withdraw(password: string): Promise<string> {
  const { data } = await apiClient.delete<{ message: string }>(memberPath, {
    data: { password, confirmed: true },
    headers: await csrfHeader(),
  });
  return data.message;
}
