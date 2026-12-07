import { expect, it } from 'vitest';
import { skiFeeGuides } from './skiFeeGuides';

it('공식 요금표의 각 행이 권종별 요금 열과 정확히 대응한다', () => {
  for (const { tables = [] } of Object.values(skiFeeGuides)) {
    for (const table of tables) {
      for (const [, ...amounts] of table.rows) {
        expect(amounts).toHaveLength(table.columns.length);
        expect(amounts.every(amount => amount > 0 && Number.isSafeInteger(amount))).toBe(true);
      }
    }
  }
});
