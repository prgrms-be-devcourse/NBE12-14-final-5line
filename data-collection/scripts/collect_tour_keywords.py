#!/usr/bin/env python3
"""Collect TourAPI KorService2 keyword search pages as reviewable raw snapshots.

Official spec: https://www.data.go.kr/data/15101578/openapi.do
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

ENDPOINT = 'https://apis.data.go.kr/B551011/KorService2/searchKeyword2'


def fetch(key: str, keyword: str, page: int) -> dict:
    params = urllib.parse.urlencode({'serviceKey': key, 'MobileOS': 'ETC', 'MobileApp': 'OUTPICK',
                                     '_type': 'json', 'keyword': keyword, 'pageNo': page, 'numOfRows': 100})
    request = urllib.request.Request(ENDPOINT + '?' + params, headers={'User-Agent': 'OUTPICK-local-collector/1.0'})
    for attempt in range(2):
        try:
            with urllib.request.urlopen(request, timeout=30) as response:
                payload = json.load(response)
            header = payload.get('response', {}).get('header', {})
            if str(header.get('resultCode')) != '0000':
                raise ValueError(f"TourAPI result {header.get('resultCode')}: {header.get('resultMsg')}")
            return payload
        except urllib.error.HTTPError as error:
            raise RuntimeError(f'TourAPI HTTP {error.code}; check approval or quota') from None
        except (urllib.error.URLError, TimeoutError):
            if attempt == 1:
                raise RuntimeError(f'TourAPI keyword page {page} timed out') from None
            time.sleep(2)
    raise AssertionError('unreachable')


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--keyword', required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--max-pages', type=int, default=0)
    args = parser.parse_args()
    key = os.environ.get('PUBLIC_DATA_API_KEY', '').strip()
    if not key:
        parser.error('Set PUBLIC_DATA_API_KEY locally')
    args.output.mkdir(parents=True, exist_ok=True)
    page = 1
    total = None
    count = 0
    manifest = []
    while total is None or count < total:
        if args.max_pages and page > args.max_pages:
            break
        target = args.output / f'page-{page:05d}.json'
        if target.exists():
            payload = json.loads(target.read_text(encoding='utf-8'))
        else:
            payload = fetch(key, args.keyword, page)
            target.write_text(json.dumps(payload, ensure_ascii=False, separators=(',', ':')) + '\n', encoding='utf-8')
        body = payload.get('response', {}).get('body', {})
        total = int(body.get('totalCount', 0))
        items = body.get('items') or {}
        rows = items.get('item', []) if isinstance(items, dict) else []
        if isinstance(rows, dict): rows = [rows]
        if not rows and count < total: raise ValueError(f'Empty page {page} before totalCount={total}')
        count += len(rows)
        manifest.append({'page': page, 'records': len(rows), 'sha256': hashlib.sha256(target.read_bytes()).hexdigest()})
        page += 1
        time.sleep(0.2)
    report = {'keyword': args.keyword, 'total_count_reported': total, 'collected_count': count,
              'complete': total is not None and count >= total, 'pages': manifest,
              'collected_at': datetime.now(timezone.utc).isoformat(timespec='seconds'),
              'db_written': False}
    (args.output / 'manifest.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(f"keyword={args.keyword} rows={count} total={total} complete={report['complete']}")


if __name__ == '__main__': main()
