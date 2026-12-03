import { describe, expect, it } from 'vitest';
import { findResortGuide } from './resortGuides';

describe('슬로프 안내 매칭', () => {
  it('홈페이지가 없는 알펜시아 스키700도 동일한 공식 코스로 연결한다', () => {
    const guide = findResortGuide('https://www.alpensia.com/ski/main.do', '알펜시아리조트 스키장');
    expect(guide?.slopes).toHaveLength(6);
    expect(findResortGuide(null, '알펜시아 스키700')).toBe(guide);
  });

  it('호스트가 유사한 다른 사이트를 공식 페이지로 연결하지 않는다', () => {
    expect(findResortGuide('https://alpensia.com.example.org', '알펜시아 스키700')).toBeUndefined();
  });
});
