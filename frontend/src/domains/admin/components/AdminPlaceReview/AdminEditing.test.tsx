// @vitest-environment jsdom
import '../../../../../tests/setup-dom';
import {render,screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {QueryClientProvider} from '@tanstack/react-query';
import {http,HttpResponse} from 'msw';
import {beforeEach,expect,it} from 'vitest';
import {server} from '../../../../../tests/mocks/server';
import {getQueryClient} from '@/shared/lib/query/queryClient';
import AdminClassification from './AdminClassification';
import AdminEvidenceEditor from './AdminEvidenceEditor';
const api='https://api.outpick.test/api/v1';
beforeEach(()=>server.use(http.get(`${api}/auth/csrf`,()=>HttpResponse.json({token:'test-csrf',headerName:'X-CSRF-TOKEN'}))));
function mount(ui:React.ReactNode){render(<QueryClientProvider client={getQueryClient()}>{ui}</QueryClientProvider>);return userEvent.setup();}
it('지역과 종목별 실내외·시즌을 선택해 저장한다',async()=>{
  let saved:unknown;
  server.use(http.get(`${api}/admin/place-regions`,()=>HttpResponse.json([{id:3,name:'강원 평창군'},{id:4,name:'경기 광주시'}])),http.patch(`${api}/admin/places/9/classification`,async({request})=>{saved=await request.json();return new HttpResponse(null,{status:204});}));
  const user=mount(<AdminClassification place={{id:9,name:'스키장',address:'주소',status:'PUBLISHED',regionId:3,regionName:'강원',latitude:37,longitude:128,nameAlias:null,description:'소개',homepage:null,sources:[],activities:[{placeActivityId:12,activityTypeId:2,activityTypeName:'스키',environmentType:'OUTDOOR',seasons:['WINTER']}]}}/>);
  await screen.findByRole('option',{name:'경기 광주시'});
  await user.selectOptions(screen.getByLabelText('지역'),'4');
  await user.selectOptions(screen.getByLabelText('스키 실내외'),'BOTH');
  await user.click(screen.getByLabelText('봄'));await user.click(screen.getByRole('button',{name:'분류 저장'}));
  await screen.findByText('분류를 저장했습니다.');
  expect(saved).toMatchObject({regionId:4,activities:[{placeActivityId:12,environmentType:'BOTH',seasons:['WINTER','SPRING']}]});
});
it('기존 운영시간을 일반 문구로 수정하고 출처를 함께 저장한다',async()=>{
  let saved:unknown;
  server.use(http.patch(`${api}/admin/places/9/facts/2`,async({request})=>{saved=await request.json();return new HttpResponse(null,{status:204});}));
  const user=mount(<AdminEvidenceEditor placeId={9} fact={{id:2,fieldKey:'operatingHours',valueJson:'"09:00~18:00"',sourceKind:'OFFICIAL_WEBSITE',sourceUrl:'https://example.com/hours',checkedAt:'2026-11-30T10:00:00',verifiedAt:null,validFrom:null,validUntil:null,status:'VERIFIED'}}/>);
  await user.click(screen.getByRole('button',{name:'내용 수정'}));await user.clear(screen.getByLabelText('이용 시간'));await user.type(screen.getByLabelText('이용 시간'),'10:00~19:00');await user.click(screen.getByRole('button',{name:'수정 저장'}));
  await screen.findByText(/수정한 정보를 검수 대기로/);expect(saved).toMatchObject({fieldKey:'operatingHours',valueJson:'"10:00~19:00"',sourceUrl:'https://example.com/hours'});
});
