// @vitest-environment jsdom
import '../../../../../tests/setup-dom';
import {render,screen,within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {http,HttpResponse} from 'msw';
import {expect,it} from 'vitest';
import {server} from '../../../../../tests/mocks/server';
import ReviewReportsAdmin from './ReviewReportsAdmin';
const api='https://api.outpick.test/api/v1';
it('후기 신고를 확인 후 반려하고 처리 이력을 조회한다',async()=>{
  Object.defineProperty(HTMLDialogElement.prototype,'showModal',{configurable:true,value:function(){this.setAttribute('open','');}});
  Object.defineProperty(HTMLDialogElement.prototype,'close',{configurable:true,value:function(){this.removeAttribute('open');}});
  let rejected=false;const filters:string[]=[];
  const report={id:4,reviewId:3,placeId:9,reviewBody:'검토할 후기',reason:'장소와 무관',status:'PENDING',createdAt:'2026-11-30T10:00:00'};
  server.use(http.get(`${api}/auth/csrf`,()=>HttpResponse.json({token:'test',headerName:'X-CSRF-TOKEN'})),http.get(`${api}/admin/review-reports`,({request})=>{const status=new URL(request.url).searchParams.get('status')??'PENDING';filters.push(status);return HttpResponse.json(status==='PENDING'?(rejected?[]:[report]):status==='REJECTED'&&rejected?[{...report,status:'REJECTED'}]:[]);}),http.patch(`${api}/admin/review-reports/4/dismiss`,()=>{rejected=true;return new HttpResponse(null,{status:204});}));
  const user=userEvent.setup();render(<ReviewReportsAdmin/>);
  await screen.findByText('검토할 후기');await user.click(screen.getByRole('button',{name:'신고 반려'}));
  expect(rejected).toBe(false);await user.click(within(screen.getByRole('alertdialog')).getByRole('button',{name:'신고 반려'}));
  await screen.findByText('신고를 반려했습니다. 후기는 유지됩니다.');expect(rejected).toBe(true);
  await user.click(screen.getByRole('button',{name:'반려'}));await screen.findByText('검토할 후기');expect(filters).toContain('REJECTED');expect(screen.queryByRole('button',{name:'후기 숨김'})).toBeNull();
});
