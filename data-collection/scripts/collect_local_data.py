#!/usr/bin/env python3
"""Build reviewable OUTPICK place candidates from local public CSV files.

No DB writes, network access, or automatic publication are performed.
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import json
import re
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

FACILITY_TYPES = {
    '승마장': '승마',
    '실외인공암벽장': '클라이밍',
    '실내인공암벽장': '클라이밍',
    '사격장': '사격·양궁',
    '양궁장': '사격·양궁',
    '국궁장': '사격·양궁',
    '빙상장': '아이스스케이팅',
}
FIELDNAMES = [
    'candidate_id', 'source', 'source_row', 'source_name', 'source_type',
    'name', 'category', 'sido', 'sigungu', 'address', 'latitude', 'longitude',
    'phone', 'homepage', 'source_status_code', 'source_deleted',
    'review_status', 'review_reason', 'source_file', 'collected_at',
]


def clean(value: str | None) -> str:
    return re.sub(r'\s+', ' ', value or '').strip()


def fingerprint(*parts: str) -> str:
    return hashlib.sha256('\x1f'.join(parts).encode('utf-8')).hexdigest()[:20]


def write_csv(path: Path, rows: list[dict]) -> None:
    with path.open('w', encoding='utf-8-sig', newline='') as stream:
        writer = csv.DictWriter(stream, fieldnames=FIELDNAMES)
        writer.writeheader()
        writer.writerows(rows)


def valid_coordinates(lat: str, lon: str) -> bool:
    try:
        latitude, longitude = float(lat), float(lon)
    except ValueError:
        return False
    # A nationwide Korean facility should be within this generous bounding box.
    return 32.0 <= latitude <= 39.5 and 124.0 <= longitude <= 132.0


def facility_candidates(path: Path, now: str, counts: Counter) -> list[dict]:
    rows = []
    with path.open(encoding='utf-8-sig', newline='') as stream:
        reader = csv.DictReader(stream)
        required = {'FCLTY_NM', 'FCLTY_TY_NM', 'FCLTY_LO', 'FCLTY_LA', 'FCLTY_STATE_CD', 'DEL_AT'}
        if not required.issubset(reader.fieldnames or []):
            raise ValueError(f'Unexpected facility CSV columns: {sorted(required - set(reader.fieldnames or []))}')
        for number, raw in enumerate(reader, 2):
            counts['facility_input'] += 1
            kind = clean(raw['FCLTY_TY_NM'])
            category = FACILITY_TYPES.get(kind)
            if not category:
                counts['facility_out_of_scope'] += 1
                continue
            name = clean(raw['FCLTY_NM'])
            address = clean(raw.get('RDNMADR_NM'))
            sido = clean(raw.get('ROAD_NM_CTPRVN_NM')) or clean(raw.get('POSESN_MBY_CTPRVN_NM'))
            sigungu = clean(raw.get('ROAD_NM_SIGNGU_NM')) or clean(raw.get('POSESN_MBY_SIGNGU_NM'))
            lat, lon = clean(raw['FCLTY_LA']), clean(raw['FCLTY_LO'])
            deleted, status = clean(raw['DEL_AT']).upper(), clean(raw['FCLTY_STATE_CD'])
            reasons = []
            if deleted == 'Y':
                state = 'EXCLUDED'
                reasons.append('source_deleted_Y')
            else:
                state = 'NEEDS_REVIEW'
                reasons.append('public_access_unverified')
                reasons.append('source_status_code_unmapped')
            if not name or not address:
                reasons.append('missing_name_or_address')
            if not valid_coordinates(lat, lon):
                reasons.append('missing_or_invalid_coordinates')
                lat = lon = ''
            rows.append({
                'candidate_id': fingerprint('PUBLIC_FACILITY_202607', name, kind, address, lat, lon),
                'source': 'PUBLIC_FACILITY_202607', 'source_row': number,
                'source_name': name, 'source_type': kind, 'name': name,
                'category': category, 'sido': sido, 'sigungu': sigungu,
                'address': address, 'latitude': lat, 'longitude': lon,
                'phone': clean(raw.get('RSPNSBLTY_TEL_NO')),
                'homepage': clean(raw.get('FCLTY_HMPG_URL')),
                'source_status_code': status, 'source_deleted': deleted,
                'review_status': state, 'review_reason': '|'.join(reasons),
                'source_file': path.name, 'collected_at': now,
            })
    return rows


def beach_candidates(path: Path, now: str, counts: Counter) -> list[dict]:
    rows = []
    with path.open(encoding='cp949', newline='') as stream:
        reader = csv.DictReader(stream)
        required = {'지자체', '관리청', '해수욕장명'}
        if not required.issubset(reader.fieldnames or []):
            raise ValueError(f'Unexpected beach CSV columns: {sorted(required - set(reader.fieldnames or []))}')
        for number, raw in enumerate(reader, 2):
            counts['beach_input'] += 1
            name = clean(raw['해수욕장명'])
            sido, sigungu = clean(raw['지자체']), clean(raw['관리청'])
            rows.append({
                'candidate_id': fingerprint('BEACH_LIST_20210501', sido, sigungu, name),
                'source': 'BEACH_LIST_20210501', 'source_row': number,
                'source_name': name, 'source_type': '해수욕장', 'name': name,
                'category': '해수욕장', 'sido': sido, 'sigungu': sigungu,
                'address': '', 'latitude': '', 'longitude': '',
                'phone': '', 'homepage': '', 'source_status_code': '',
                'source_deleted': '', 'review_status': 'NEEDS_REVIEW',
                'review_reason': 'stale_2021_source|missing_address|missing_coordinates|current_operation_unverified',
                'source_file': path.name, 'collected_at': now,
            })
    return rows


def mark_duplicates(rows: list[dict], counts: Counter) -> None:
    seen = {}
    for row in rows:
        key = (row['source'], clean(row['sido']).casefold(), clean(row['sigungu']).casefold(),
               clean(row['name']).casefold(), clean(row['address']).casefold())
        prior = seen.get(key)
        if prior is not None and row['review_status'] != 'EXCLUDED':
            row['review_status'] = 'DUPLICATE_CANDIDATE'
            row['review_reason'] += f'|possible_duplicate_of_row_{prior}'
            counts['duplicate_candidates'] += 1
        else:
            seen[key] = row['source_row']


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--facilities', type=Path, required=True)
    parser.add_argument('--beaches', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    for path in (args.facilities, args.beaches):
        if not path.is_file():
            parser.error(f'Input file not found: {path}')
    args.output.mkdir(parents=True, exist_ok=True)
    now = datetime.now(timezone.utc).isoformat(timespec='seconds')
    counts = Counter()
    rows = facility_candidates(args.facilities, now, counts) + beach_candidates(args.beaches, now, counts)
    mark_duplicates(rows, counts)
    counts.update({f'category_{key}': value for key, value in Counter(r['category'] for r in rows).items()})
    counts.update({f'status_{key}': value for key, value in Counter(r['review_status'] for r in rows).items()})
    write_csv(args.output / 'all_candidates.csv', rows)
    category_dir = args.output / 'categories'
    category_dir.mkdir(exist_ok=True)
    for category in sorted({row['category'] for row in rows}):
        write_csv(category_dir / f'{category}.csv', [row for row in rows if row['category'] == category])
    write_csv(args.output / 'review_required.csv', [r for r in rows if r['review_status'] == 'NEEDS_REVIEW'])
    write_csv(args.output / 'excluded.csv', [r for r in rows if r['review_status'] == 'EXCLUDED'])
    write_csv(args.output / 'duplicate_candidates.csv', [r for r in rows if r['review_status'] == 'DUPLICATE_CANDIDATE'])
    write_csv(args.output / 'missing_coordinates.csv', [r for r in rows if not r['latitude'] or not r['longitude']])
    input_manifest = []
    for path in (args.facilities, args.beaches):
        digest = hashlib.sha256()
        with path.open('rb') as stream:
            for chunk in iter(lambda: stream.read(1024 * 1024), b''):
                digest.update(chunk)
        input_manifest.append({'path': str(path), 'sha256': digest.hexdigest(), 'bytes': path.stat().st_size})
    report = {'generated_at': now, 'inputs': input_manifest,
              'counts': dict(sorted(counts.items())), 'db_ready_count': 0,
              'caveat': 'No candidate is verified for public use; status codes need the official codebook.'}
    (args.output / 'report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
