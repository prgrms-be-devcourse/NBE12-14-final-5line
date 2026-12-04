// Compare a fresh public API read with the actual export; a changed listing requires a new build.
import assert from 'node:assert/strict';
import { readFile, readdir, stat } from 'node:fs/promises';
import nextEnv from '@next/env';
import { getIndexablePlaceIds } from '../src/domains/place/lib/placeIndex.ts';

process.env.NODE_ENV = 'production';
nextEnv.loadEnvConfig(process.cwd(), false);
const exportDirectory = process.argv[2] ?? 'out';
const expected = await getIndexablePlaceIds();
const sitemap = await readFile(`${exportDirectory}/sitemap.xml`, 'utf8');
const sitemapIds = [];
for (const [, location] of sitemap.matchAll(/<loc>([^<]+)<\/loc>/g)) {
  const match = /^\/places\/p\/(\d+)\/?$/.exec(new URL(location).pathname);
  if (match) sitemapIds.push(Number(match[1]));
}
const pages = (await readdir(`${exportDirectory}/places/p`, { withFileTypes: true }))
  .filter(entry => entry.isDirectory() && /^\d+$/.test(entry.name))
  .map(entry => Number(entry.name));
const ascending = (a, b) => a - b;
assert.deepEqual(sitemapIds.sort(ascending), expected, '공개 API와 sitemap 장소가 다릅니다.');
assert.deepEqual(pages.sort(ascending), expected, '공개 API와 정적 상세 페이지가 다릅니다.');
for (const id of pages) {
  assert.ok((await stat(`${exportDirectory}/places/p/${id}/index.html`)).size > 0, `빈 장소 페이지 ${id}`);
}
console.log(`공개 API · sitemap · 정적 HTML 일치: ${pages.length}곳`);
