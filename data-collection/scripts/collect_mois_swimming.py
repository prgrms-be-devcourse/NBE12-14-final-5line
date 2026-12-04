#!/usr/bin/env python3
"""Collect MOIS swimming business licence records without touching OUTPICK DB.

Official specification: https://www.data.go.kr/data/15155038/openapi.do
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import socket
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

ENDPOINT = 'https://apis.data.go.kr/1741000/swimming_pools/info'
PAGE_SIZE = 100  # Official Swagger maximum.


def fetch_page(key: str, page: int, name_contains: str | None = None) -> dict:
    query = {'serviceKey': key, 'pageNo': page, 'numOfRows': PAGE_SIZE, 'returnType': 'json'}
    if name_contains:
        query['cond[BPLC_NM::LIKE]'] = name_contains
    params = urllib.parse.urlencode(query)
    request = urllib.request.Request(ENDPOINT + '?' + params,
                                     headers={'User-Agent': 'OUTPICK-local-collector/1.0'})
    # Do not log request URLs: they contain the API key.
    for attempt in range(3):
        try:
            with urllib.request.urlopen(request, timeout=45) as response:
                payload = json.load(response)
            if not isinstance(payload, dict):
                raise ValueError('Unexpected non-object API response')
            header = payload.get('response', {}).get('header', {})
            if str(header.get('resultCode')) not in ('00', '0'):
                raise ValueError(f"API result code {header.get('resultCode')}: {header.get('resultMsg')}")
            return payload
        except (urllib.error.URLError, TimeoutError, socket.timeout) as error:
            if attempt == 2:
                raise RuntimeError(f'Page {page} failed after 3 attempts: {type(error).__name__}') from None
            time.sleep(2 ** attempt)
    raise AssertionError('unreachable')


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--max-pages', type=int, default=0, help='0 collects every page')
    parser.add_argument('--name-contains', help='Official BPLC_NM LIKE filter; use a separate output per keyword')
    args = parser.parse_args()
    key = os.environ.get('PUBLIC_DATA_API_KEY', '').strip()
    if not key:
        parser.error('Set PUBLIC_DATA_API_KEY in the local environment; never put it in the command line')
    if args.max_pages < 0:
        parser.error('--max-pages must be nonnegative')
    args.output.mkdir(parents=True, exist_ok=True)
    page = 1
    total = None
    collected = 0
    manifest = []
    while total is None or collected < total:
        if args.max_pages and page > args.max_pages:
            break
        target = args.output / f'page-{page:05d}.json'
        if target.exists():
            payload = json.loads(target.read_text(encoding='utf-8'))
        else:
            payload = fetch_page(key, page, args.name_contains)
            target.write_text(json.dumps(payload, ensure_ascii=False, separators=(',', ':')) + '\n', encoding='utf-8')
        body = payload.get('response', {}).get('body', {})
        total = int(body.get('totalCount', 0))
        items = body.get('items') or {}
        records = items.get('item', []) if isinstance(items, dict) else []
        if isinstance(records, dict):
            records = [records]
        if not isinstance(records, list):
            raise ValueError(f'Unexpected items format on page {page}')
        if not records and collected < total:
            raise ValueError(f'Empty page {page} before totalCount={total}')
        digest = hashlib.sha256(target.read_bytes()).hexdigest()
        manifest.append({'page': page, 'records': len(records), 'sha256': digest, 'file': target.name})
        collected += len(records)
        print(f'page={page} records={len(records)} collected={collected} total={total}')
        page += 1
        time.sleep(0.2)
    report = {'source': 'MOIS_SWIMMING_POOLS', 'name_contains': args.name_contains, 'specification': 'https://www.data.go.kr/data/15155038/openapi.do',
              'collected_at': datetime.now(timezone.utc).isoformat(timespec='seconds'),
              'total_count_reported': total, 'collected_count': collected,
              'complete': total is not None and collected >= total,
              'pages': manifest, 'db_written': False}
    (args.output / 'manifest.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(f"complete={report['complete']} pages={len(manifest)} records={collected}")


if __name__ == '__main__':
    main()
