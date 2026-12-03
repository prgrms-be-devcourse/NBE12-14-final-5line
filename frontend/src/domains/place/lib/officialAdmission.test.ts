import { describe, expect, it } from 'vitest';
import { currentOfficialAdmission } from './officialAdmission';

describe('공식 홈페이지 요금', () => {
  it('워터파크는 방문일에 해당하는 시즌의 정상가만 제공한다', () => {
    const place = { name: '클럽디 오아시스' };
    expect(currentOfficialAdmission(place, '2026-10-31')).toEqual([]);
    expect(currentOfficialAdmission(place, '2026-12-02').map(price => price.validUntil)).toEqual(['2026-12-18']);
    expect(currentOfficialAdmission(place, '2026-12-19').map(price => price.ticketName)).toEqual(['워터파크·스파 통합권(종일)']);
    expect(currentOfficialAdmission(place, '2027-03-03')).toEqual([]);
  });

  it('레일바이크 정가는 차량과 탑승 인원 단위를 보존한다', () => {
    const rates = currentOfficialAdmission({ name: '삼척 해양레일바이크' }, '2026-12-02');
    expect(rates.map(price => [price.priceUnit, price.passengerCount, price.amountKrw])).toEqual([
      ['VEHICLE', 2, 25000], ['VEHICLE', 4, 35000],
    ]);
  });
  it('루지 탑승 횟수별 요금을 구분한다', () => {
    const fares = currentOfficialAdmission({ name: '경주루지월드' }, '2026-12-02');
    expect(fares.map(fare => [fare.useCount, fare.amountKrw])).toEqual([
      [1, 18000], [2, 27000], [3, 33000], [5, 38000],
    ]);
  });

  it('눈썰매장 정상 요금은 공지된 기간과 이용시간을 보존한다', () => {
    const place = { name: '곤지암리조트 눈썰매장' };
    expect(currentOfficialAdmission(place, '2026-12-24')).toEqual([]);
    expect(currentOfficialAdmission(place, '2026-12-25').map(fare => [
      fare.dayType, fare.durationMinutes, fare.amountKrw,
    ])).toEqual([['WEEKDAY', 120, 26000], ['WEEKEND', 120, 29000]]);
  });
});
