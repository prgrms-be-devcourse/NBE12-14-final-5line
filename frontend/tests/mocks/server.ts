import { setupServer } from 'msw/node';
import { http, HttpResponse } from 'msw';

// 기존 회원 조회 테스트는 세션이 존재하는 상태를 기본으로 하며 비회원 테스트는 덮어씁니다.
export const server = setupServer(http.get('*/api/v1/auth/session', () =>
  HttpResponse.json({ authenticated: true, canRefresh: false })));
