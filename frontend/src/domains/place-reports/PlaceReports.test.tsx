// @vitest-environment jsdom
import '../../../tests/setup-dom';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { afterEach, expect, it, vi } from 'vitest';
import PlaceReportForm from './PlaceReportForm';
import PlaceReports from './PlaceReports';
const api=vi.hoisted(()=>({create:vi.fn(),list:vi.fn(),process:vi.fn()}));
vi.mock('@/shared/lib/http/apiClient',()=>({apiClient:{post:api.create}}));
vi.mock('@/domains/member/api/memberApi',()=>({csrfHeader:async()=>({})}));
vi.mock('./api',async()=>{const original=await vi.importActual<typeof import('./api')>('./api');return {...original,loadPlaceReports:api.list,processPlaceReport:api.process};});
vi.mock('@/domains/admin/components/AdminPlaceReview/AdminPlaceDetail',()=>({default:()=> <div>장소 수정 화면</div>}));
afterEach(()=>{cleanup();vi.clearAllMocks();});
it('제보를 접수하고 본인 제보 상태 링크를 표시한다',async()=>{
  api.create.mockResolvedValue({});const user=userEvent.setup();render(<PlaceReportForm placeId={683}/>);
  await user.click(screen.getByRole('button',{name:'오류 제보'}));
  await user.type(screen.getByRole('textbox',{name:/제보 내용/}),'운영시간 변경');
  await user.click(screen.getByRole('button',{name:'제보 보내기'}));
  expect(await screen.findByRole('link',{name:'내 제보 상태 보기'})).toBeTruthy();
  expect(api.create).toHaveBeenCalledWith('/api/v1/places/683/reports',expect.objectContaining({description:'운영시간 변경'}),expect.anything());
});
it('관리자는 답변 없이 완료할 수 없으며 제보에서 장소 수정으로 이동한다',async()=>{
  api.list.mockResolvedValue({items:[{id:1,placeId:683,placeName:'오투리조트',category:'HOURS',description:'시간 변경',status:'PENDING',createdAt:'2026-11-30T12:00:00'}],total:1,size:20,page:0});
  const user=userEvent.setup();const client=new QueryClient({defaultOptions:{queries:{retry:false}}});
  render(<QueryClientProvider client={client}><PlaceReports admin/></QueryClientProvider>);
  await screen.findByText('시간 변경');
  expect(screen.getByRole('button',{name:'처리 완료'})).toHaveProperty('disabled',true);
  await user.type(screen.getByRole('textbox',{name:'처리 답변'}),'확인했습니다.');
  await user.click(screen.getByRole('button',{name:'처리 완료'}));
  await waitFor(()=>expect(api.process).toHaveBeenCalledWith(1,'RESOLVED','확인했습니다.'));
  await user.click(screen.getByRole('button',{name:'장소 정보 수정'}));
  expect(screen.getByText('장소 수정 화면')).toBeTruthy();
});
