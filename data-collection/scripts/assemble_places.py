#!/usr/bin/env python3
"""Assemble source-labelled place candidates; never publish or write to DB."""
from __future__ import annotations

import argparse
import csv
import hashlib
import json
import re
from collections import Counter, defaultdict
from pathlib import Path

TOUR_KEYWORDS = {
    '해수욕장': '해수욕장', '워터파크': '워터파크', '루지': '루지·레일바이크·중력 레이싱',
    '레일바이크': '루지·레일바이크·중력 레이싱', '중력레이싱': '루지·레일바이크·중력 레이싱',
    '패러글라이딩': '패러글라이딩·실내 스카이다이빙',
    '실내스카이다이빙': '패러글라이딩·실내 스카이다이빙',
    '스카이다이빙': '패러글라이딩·실내 스카이다이빙',
    '플라이스테이션': '패러글라이딩·실내 스카이다이빙',
    '승마': '승마', '클라이밍': '클라이밍', '사격장': '사격·양궁', '양궁장': '사격·양궁',
    '트램폴린': '실내 액티비티', '방탈출': '실내 액티비티', '실내놀이터': '실내 액티비티',
    '다이빙풀': '다이빙풀', '잠수풀': '다이빙풀', '다이빙': '다이빙풀', '스키장': '스키', '빙상장': '아이스스케이팅',
    '아이스링크': '아이스스케이팅', '카트': '레이싱 카트',
    '번지점프': '번지점프', '눈썰매장': '눈썰매',
}
CATEGORIES = [
    '해수욕장', '워터파크', '루지·레일바이크·중력 레이싱',
    '패러글라이딩·실내 스카이다이빙', '승마', '클라이밍', '사격·양궁',
    '실내 액티비티', '다이빙풀', '스키', '아이스스케이팅',
    '레이싱 카트', '번지점프', '눈썰매',
]
EXCLUDED = re.compile(r'서핑|\bSUP\b|카약|스노클|스쿠버', re.I)
MOIS_PATTERNS = {
    '워터파크': re.compile(r'워터\s*파크|워터\s*랜드|워터\s*월드|워터\s*피아|아쿠아\s*파크|아쿠아\s*월드|아쿠아\s*필드|아쿠아나|물놀이\s*장|물놀이\s*터', re.I),
    '루지·레일바이크·중력 레이싱': re.compile(r'루지|레일\s*바이크|중력\s*레이싱', re.I),
    '스키': re.compile(r'스키장|스키\s*리조트', re.I),
    '레이싱 카트': re.compile(r'카트\s*장|카트\s*레이싱', re.I),
    '눈썰매': re.compile(r'눈썰매|썰매장', re.I),
    '실내 액티비티': re.compile(r'트램폴린|방탈출|실내\s*놀이터', re.I),
}
FIELDS = ['source', 'source_id', 'name', 'categories', 'address', 'sido', 'sigungu',
          'latitude', 'longitude', 'source_x_epsg5174', 'source_y_epsg5174', 'phone',
          'source_status', 'review_status', 'review_reason', 'source_path', 'duplicate_group']


def read_csv(path: Path) -> list[dict]:
    with path.open(encoding='utf-8-sig', newline='') as stream:
        return list(csv.DictReader(stream))


def rows_in_api_pages(directory: Path):
    for page in sorted(directory.glob('page-*.json')):
        payload = json.loads(page.read_text(encoding='utf-8'))
        body = payload['response']['body']
        rows = (body.get('items') or {}).get('item', [])
        if isinstance(rows, dict): rows = [rows]
        for row in rows:
            yield row, page


def clean(value) -> str:
    return re.sub(r'\s+', ' ', str(value or '')).strip()


def is_korean_coord(lat: str, lon: str) -> bool:
    try: return 32 <= float(lat) <= 39.5 and 124 <= float(lon) <= 132
    except ValueError: return False


def save_csv(path: Path, rows: list[dict]) -> None:
    with path.open('w', encoding='utf-8-sig', newline='') as stream:
        writer = csv.DictWriter(stream, fieldnames=FIELDS)
        writer.writeheader(); writer.writerows(rows)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--raw', type=Path, required=True)
    parser.add_argument('--local', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    combined: dict[tuple[str, str], dict] = {}
    source_rows = Counter()

    for row in read_csv(args.local / 'all_candidates.csv'):
        if row['review_status'] == 'DUPLICATE_CANDIDATE':
            # Keep duplicate candidates in the review file, not the combined list.
            continue
        source = row['source']
        source_id = row['candidate_id']
        combined[(source, source_id)] = {
            'source': source, 'source_id': source_id, 'name': row['name'],
            'categories': row['category'], 'address': row['address'],
            'sido': row['sido'], 'sigungu': row['sigungu'],
            'latitude': row['latitude'], 'longitude': row['longitude'],
            'source_x_epsg5174': '', 'source_y_epsg5174': '',
            'phone': row['phone'], 'source_status': row['source_status_code'],
            'review_status': row['review_status'], 'review_reason': row['review_reason'],
            'source_path': row['source_file'], 'duplicate_group': '',
        }
        source_rows[source] += 1

    for row in read_csv(args.local / 'waterpark_candidates.csv'):
        source = 'MOIS_SWIMMING_POOLS'
        combined[(source, row['source_id'])] = {
            'source': source, 'source_id': row['source_id'], 'name': row['name'],
            'categories': '워터파크', 'address': row['road_address'] or row['lot_address'],
            'sido': '', 'sigungu': '', 'latitude': '', 'longitude': '',
            'source_x_epsg5174': '', 'source_y_epsg5174': '',
            'phone': row['phone'], 'source_status': row['status_name'],
            'review_status': row['review_status'], 'review_reason': row['review_reason'],
            'source_path': row['source_page'], 'duplicate_group': '',
        }
        source_rows[source] += 1

    for service in ['sledding', 'registered_sports', 'amusement', 'resorts']:
        directory = args.raw / f'mois-{service}'
        manifest_path = directory / 'manifest.json'
        if not manifest_path.exists() or not json.loads(manifest_path.read_text())['complete']:
            continue
        for row, page in rows_in_api_pages(directory):
            name = clean(row.get('BPLC_NM'))
            if not name or EXCLUDED.search(name): continue
            categories = {'눈썰매'} if service == 'sledding' else {
                category for category, pattern in MOIS_PATTERNS.items() if pattern.search(name)
            }
            if not categories: continue
            municipality, management = clean(row.get('OPN_ATMY_GRP_CD')), clean(row.get('MNG_NO'))
            if not municipality or not management: continue
            source = f'MOIS_{service.upper()}'
            source_id = municipality + ':' + management
            status = clean(row.get('SALS_STTS_NM'))
            closed = any(word in status for word in ('폐업', '취소', '말소'))
            combined[(source, source_id)] = {
                'source': source, 'source_id': source_id, 'name': name,
                'categories': '|'.join(sorted(categories)),
                'address': clean(row.get('ROAD_NM_ADDR')) or clean(row.get('LOTNO_ADDR')),
                'sido': '', 'sigungu': '', 'latitude': '', 'longitude': '',
                'source_x_epsg5174': clean(row.get('CRD_INFO_X')),
                'source_y_epsg5174': clean(row.get('CRD_INFO_Y')),
                'phone': clean(row.get('TELNO')), 'source_status': status,
                'review_status': 'EXCLUDED_SOURCE_STATUS' if closed else 'NEEDS_REVIEW',
                'review_reason': 'source_closed_or_cancelled' if closed else 'activity_and_public_access_unverified',
                'source_path': str(page.relative_to(args.raw)), 'duplicate_group': '',
            }
            source_rows[source] += 1

    for keyword, category in TOUR_KEYWORDS.items():
        directory = args.raw / f'tour-{keyword}'
        manifest_path = directory / 'manifest.json'
        if not manifest_path.exists() or not json.loads(manifest_path.read_text())['complete']:
            continue
        for row, page in rows_in_api_pages(directory):
            source_id, name = clean(row.get('contentid')), clean(row.get('title'))
            if not source_id or not name or EXCLUDED.search(name): continue
            if category == '다이빙풀' and not re.search(r'잠수풀|다이빙\s*풀', name): continue
            key = ('TOUR_API', source_id)
            lat, lon = clean(row.get('mapy')), clean(row.get('mapx'))
            if not is_korean_coord(lat, lon): lat = lon = ''
            if key in combined:
                categories = set(combined[key]['categories'].split('|'))
                categories.add(category)
                combined[key]['categories'] = '|'.join(sorted(categories))
                continue
            combined[key] = {
                'source': 'TOUR_API', 'source_id': source_id, 'name': name,
                'categories': category, 'address': clean(row.get('addr1')),
                'sido': '', 'sigungu': '', 'latitude': lat, 'longitude': lon,
                'source_x_epsg5174': '', 'source_y_epsg5174': '',
                'phone': clean(row.get('tel')), 'source_status': '',
                'review_status': 'NEEDS_REVIEW',
                'review_reason': 'activity_and_current_operation_unverified',
                'source_path': str(page.relative_to(args.raw)), 'duplicate_group': '',
            }
            source_rows['TOUR_API'] += 1

    rows = list(combined.values())
    groups = defaultdict(list)
    for row in rows:
        # Exact normalized name+address is only a candidate; no records are merged across sources.
        name = re.sub(r'[^0-9a-z가-힣]', '', row['name'].casefold())
        address = re.sub(r'\s+', '', row['address'].casefold())
        if name and address:
            groups[(name, address)].append(row)
    duplicate_groups = 0
    for key, members in groups.items():
        if len(members) > 1:
            duplicate_groups += 1
            group_id = hashlib.sha256(('|'.join(key)).encode()).hexdigest()[:12]
            for row in members: row['duplicate_group'] = group_id

    # The 2021 beach list has no address. Match only equal beach names plus the same municipality in TourAPI address.
    old_beaches = [r for r in rows if r['source'] == 'BEACH_LIST_20210501']
    tour_beaches = [r for r in rows if r['source'] == 'TOUR_API' and '해수욕장' in r['categories'].split('|')]
    beach_match_groups = 0
    beach_key = lambda value: re.sub(r'[^가-힣0-9]', '', value).replace('해수욕장', '').replace('해변', '')
    for old in old_beaches:
        if old['duplicate_group'] or not old['sigungu']: continue
        matches = [r for r in tour_beaches if beach_key(r['name']) == beach_key(old['name'])
                   and old['sigungu'] in r['address']]
        if len(matches) == 1 and not matches[0]['duplicate_group']:
            group_id = hashlib.sha256((old['source_id'] + ':' + matches[0]['source_id']).encode()).hexdigest()[:12]
            old['duplicate_group'] = group_id
            matches[0]['duplicate_group'] = group_id
            beach_match_groups += 1

    args.output.mkdir(parents=True, exist_ok=True)
    save_csv(args.output / 'all_source_candidates.csv', rows)
    for category in CATEGORIES:
        save_csv(args.output / f'category_{category}.csv', [r for r in rows if category in r['categories'].split('|')])
    save_csv(args.output / 'closed_excluded.csv', [r for r in rows if r['review_status'].startswith('EXCLUDED')])
    save_csv(args.output / 'possible_cross_source_duplicates.csv', [r for r in rows if r['duplicate_group']])
    save_csv(args.output / 'missing_coordinates.csv', [r for r in rows if not r['latitude'] or not r['longitude']])
    category_counts = {category: sum(category in r['categories'].split('|') for r in rows) for category in CATEGORIES}
    report = {'source_records_unique_within_source': len(rows), 'source_counts': dict(Counter(r['source'] for r in rows)),
              'category_candidate_counts': category_counts, 'review_status_counts': dict(Counter(r['review_status'] for r in rows)),
              'missing_wgs84_coordinates': sum(not r['latitude'] for r in rows),
              'exact_name_address_duplicate_groups': duplicate_groups,
              'beach_name_municipality_match_groups': beach_match_groups,
              'db_ready_count': 0,
              'limitations': ['All category counts are search candidates, not verified public facilities.',
                              'Beach 2021 list is stale and has no coordinates.',
                              'MOIS EPSG:5174 coordinates are retained as raw values; conversion is pending.',
                              'Cross-source duplicate groups are not auto-merged.',
                              'Only confirmed source APIs and supplied CSVs were used.']}
    (args.output / 'collection_report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == '__main__': main()
