// CI builds against a loopback fixture. Release builds always use the configured public API.
import { createServer } from 'node:http';
import { spawn } from 'node:child_process';
import { once } from 'node:events';
import { readFile } from 'node:fs/promises';
import assert from 'node:assert/strict';

const place = { id: 1, name: 'CI 정적 페이지 검증', address: null, activities: [] };
const server = createServer((request, response) => {
  const { pathname } = new URL(request.url, 'http://localhost');
  response.setHeader('Content-Type', 'application/json');
  if (pathname === '/api/v1/places') {
    response.end(JSON.stringify({ items: [place], hasNext: false, totalElements: null }));
  } else if (pathname === '/api/v1/places/1') {
    response.end(JSON.stringify(place));
  } else {
    response.writeHead(404).end();
  }
});
server.listen(0, '127.0.0.1');
await once(server, 'listening');
try {
  const build = spawn('npm', ['run', 'build'], {
    stdio: 'inherit',
    env: { ...process.env, NEXT_PUBLIC_API_BASE_URL: '/', OUTPICK_PLACE_BUILD_API_URL: `http://127.0.0.1:${server.address().port}` },
  });
  const [code] = await once(build, 'exit');
  assert.equal(code, 0, '정적 빌드 실패');
  assert.match(await readFile('out/sitemap.xml', 'utf8'), /\/places\/p\/1\//);
  assert.ok((await readFile('out/places/p/1/index.html', 'utf8')).includes(place.name));
} finally {
  server.close();
}
