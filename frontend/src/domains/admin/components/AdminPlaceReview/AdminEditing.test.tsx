// @vitest-environment jsdom
import '../../../../../tests/setup-dom';
import {render,screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {QueryClientProvider} from '@tanstack/react-query';
import {http,HttpResponse} from 'msw';
import {beforeEach,expect,it} from 'vitest';
import {server} from '../../../../../tests/mocks/server';
import {getQueryClient} from '@/shared/lib/query/queryClient';
import AdminEvidenceEditor from './AdminEvidenceEditor';
const api='https://api.outpick.test/api/v1';
beforeEach(()=>server.use(http.get(`${api}/auth/csrf`,()=>HttpResponse.json({token:'test-csrf',headerName:'X-CSRF-TOKEN'}))));
function mount(ui:React.ReactNode){render(<QueryClientProvider client={getQueryClient()}>{ui}</QueryClientProvider>);return userEvent.setup();}
it('기존 운영시간을 일반 문구로 수정하고 출처를 함께 저장한다',async()=>{
  let saved:unknown;
  server.use(http.patch(`${api}/admin/places/9/facts/2`,async({request})=>{saved=await request.json();return new HttpResponse(null,{status:204});}));
  const user=mount(<AdminEvidenceEditor placeId={9} fact={{id:2,revision:'0'.repeat(64),fieldKey:'operatingHours',valueJson:'"09:00~18:00"',sourceKind:'OFFICIAL_WEBSITE',sourceUrl:'https://example.com/hours',checkedAt:'2026-11-30T10:00:00',verifiedAt:null,validFrom:null,validUntil:null,status:'VERIFIED'}}/>);
  await user.click(screen.getByRole('button',{name:'내용 수정'}));await user.clear(screen.getByLabelText('이용 시간'));await user.type(screen.getByLabelText('이용 시간'),'10:00~19:00');await user.click(screen.getByRole('button',{name:'수정 저장'}));
  await screen.findByText(/수정한 정보를 검수 대기로/);expect(saved).toMatchObject({fieldKey:'operatingHours',valueJson:'"10:00~19:00"',sourceUrl:'https://example.com/hours'});
});
