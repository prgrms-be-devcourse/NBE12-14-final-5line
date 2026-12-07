// @vitest-environment jsdom
import '../../../../../../../tests/setup-dom';
import { render, screen, within } from '@testing-library/react';
import { expect, it } from 'vitest';
import type { VerifiedPlacePrice } from '@/domains/place/types/placeApi.type';
import PlaceVerifiedPricePanel from './PlaceVerifiedPricePanel';
const price=(values:Partial<VerifiedPlacePrice>):VerifiedPlacePrice=>({priceKind:'ADMISSION',ticketName:'리프트권',priceType:null,ageBand:'ADULT',dayType:null,seasonLabel:null,amountKrw:50000,freeOfCharge:false,priceUnit:'PERSON',durationMinutes:240,useCount:null,passengerCount:null,equipmentType:null,equipmentIncluded:null,mandatoryExtraCost:null,residencyCondition:null,rawPriceText:null,additionalConditions:null,sourceUrl:null,verifiedAt:null,validFrom:null,validUntil:null,...values});
it('시간권과 장비 대여를 별도 표로 표시하고 무료·미확인 금액을 구분한다',()=>{
  render(<PlaceVerifiedPricePanel prices={[price({}),price({durationMinutes:480,amountKrw:80000}),price({priceKind:'RENTAL',equipmentType:'스키',ticketName:null,amountKrw:0,freeOfCharge:true}),price({priceKind:'RENTAL',equipmentType:'보드',ticketName:null,amountKrw:null})]}/>);
  const lift=screen.getByRole('table',{name:'이용권 요금표'});
  expect(within(lift).getByText('4시간 · 1인')).toBeTruthy();
  expect(within(lift).getByText('8시간 · 1인')).toBeTruthy();
  expect(within(lift).getByText('50,000원')).toBeTruthy();
  const rental=screen.getByRole('table',{name:'장비 대여 요금표'});
  expect(within(rental).getByText('무료')).toBeTruthy();
  expect(within(rental).queryByText('금액 미확인')).toBeNull();
  expect(within(rental).queryByText('보드')).toBeNull();
});

it('같은 이용권의 평일·주말 요금을 한 행에서 비교한다', () => {
  render(<PlaceVerifiedPricePanel prices={[
    price({ dayType: 'WEEKDAY' }),
    price({ dayType: 'WEEKEND', amountKrw: 70000 }),
    price({ dayType: 'WEEKDAY', durationMinutes: 480, amountKrw: 80000 }),
  ]}/>);
  const table = within(screen.getByRole('table', { name: '이용권 요금표' }));
  expect(table.getByRole('columnheader', { name: '평일' })).toBeTruthy();
  expect(table.getByRole('columnheader', { name: '주말' })).toBeTruthy();
  const rows = table.getAllByRole('row');
  expect(within(rows[1]).getByText('50,000원')).toBeTruthy();
  expect(within(rows[1]).getByText('70,000원')).toBeTruthy();
  expect(within(rows[2]).getByText('80,000원')).toBeTruthy();
});
