import { describe, expect, it } from 'vitest';
import { readWaterparkFacilities } from './waterparkFacilities';

describe('워터파크 물놀이 시설', () => {
  it('기존 자료의 실내·실외를 유지하고 부대시설은 어트랙션에서 제외한다', () => {
    const sourceUrl = 'https://example.com/official';
    const facilities = readWaterparkFacilities([{
      label: '이용가능시설', text: '[실내시설] 아쿠아풀, 슬라이드[실외시설] 키즈풀, 선베드\\n[부대시설] 의무실',
      sourceUrl,
    }]);
    expect(facilities.map(item => [item.name, item.environment])).toEqual([
      ['아쿠아풀', '실내'], ['슬라이드', '실내'], ['키즈풀', '실외'],
    ]);
    expect(facilities.every(item => item.source === sourceUrl && item.height === undefined && item.operation === undefined)).toBe(true);
  });
});
