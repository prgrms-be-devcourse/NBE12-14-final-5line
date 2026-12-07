#!/usr/bin/env python3
"""Turn MOIS swimming licence search results into waterpark review candidates.

Names only identify candidates. No record is declared publicly visitable or DB ready.
"""
from __future__ import annotations

import argparse
import csv
import json
import re
from collections import Counter
from pathlib import Path

STRONG = re.compile(r'워터\s*파크|워터\s*랜드|워터\s*월드|워터\s*피아|워터\s*하우스|아쿠아\s*파크|아쿠아\s*월드|아쿠아\s*필드|아쿠아나|물놀이\s*장|물놀이\s*터|캐리비안', re.I)
POSSIBLE = re.compile(r'워터|아쿠아|물놀이', re.I)
COLUMNS = ['source_id', 'name', 'road_address', 'lot_address', 'phone', 'status_name',
           'status_code', 'category', 'match_strength', 'review_status', 'review_reason',
           'source_x_epsg5174', 'source_y_epsg5174', 'source_updated_at', 'source_page']


def write_csv(path: Path, rows: list[dict]) -> None:
    with path.open('w', encoding='utf-8-sig', newline='') as stream:
        writer = csv.DictWriter(stream, fieldnames=COLUMNS)
        writer.writeheader()
        writer.writerows(rows)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--raw-root', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    records = {}
    pages = 0
    for path in sorted(args.raw_root.glob('mois-swimming-*/page-*.json')):
        pages += 1
        payload = json.loads(path.read_text(encoding='utf-8'))
        items = payload['response']['body']['items']['item']
        if isinstance(items, dict):
            items = [items]
        for item in items:
            municipality = str(item.get('OPN_ATMY_GRP_CD') or '').strip()
            management = str(item.get('MNG_NO') or '').strip()
            if not municipality or not management:
                continue
            identity = municipality + ':' + management
            # The same licence can appear under more than one keyword; MNG_NO alone repeats across municipalities.
            records.setdefault(identity, (item, str(path.relative_to(args.raw_root))))
    candidates = []
    weak = []
    for identity, (item, page_name) in records.items():
        name = str(item.get('BPLC_NM') or '').strip()
        strong = bool(STRONG.search(name))
        if not strong and not POSSIBLE.search(name):
            continue
        status = str(item.get('SALS_STTS_NM') or '').strip()
        closed = '폐업' in status or '취소' in status or '말소' in status
        if closed:
            review = 'EXCLUDED_SOURCE_STATUS'
            reason = 'source_closed_or_cancelled'
        else:
            review = 'NEEDS_REVIEW'
            reason = 'waterpark_activity_and_public_access_unverified'
            if status != '영업/정상':
                reason += '|source_status_needs_review'
        row = {
            'source_id': identity, 'name': name,
            'road_address': str(item.get('ROAD_NM_ADDR') or '').strip(),
            'lot_address': str(item.get('LOTNO_ADDR') or '').strip(),
            'phone': str(item.get('TELNO') or '').strip(),
            'status_name': status, 'status_code': str(item.get('SALS_STTS_CD') or '').strip(),
            'category': '워터파크', 'match_strength': 'NAME_STRONG' if strong else 'NAME_WEAK',
            'review_status': review, 'review_reason': reason,
            'source_x_epsg5174': str(item.get('CRD_INFO_X') or '').strip(),
            'source_y_epsg5174': str(item.get('CRD_INFO_Y') or '').strip(),
            'source_updated_at': str(item.get('DAT_UPDT_PNT') or '').strip(),
            'source_page': page_name,
        }
        (candidates if strong else weak).append(row)
    args.output.mkdir(parents=True, exist_ok=True)
    write_csv(args.output / 'waterpark_candidates.csv', candidates)
    write_csv(args.output / 'waterpark_weak_name_review.csv', weak)
    write_csv(args.output / 'waterpark_excluded.csv', [r for r in candidates if r['review_status'].startswith('EXCLUDED')])
    report = {'source': 'MOIS_SWIMMING_POOLS', 'pages_read': pages,
              'distinct_licences_in_search_results': len(records),
              'strong_name_candidates': len(candidates), 'weak_name_review': len(weak),
              'strong_status_counts': dict(Counter(r['review_status'] for r in candidates)),
              'db_ready_count': 0,
              'limitations': ['Search used only names containing 워터, 아쿠아, 물놀이.',
                              'Waterpark activity and public access are not independently verified.',
                              'Coordinates remain in source EPSG:5174 and are not map-ready.']}
    (args.output / 'waterpark_report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
