#!/usr/bin/env python3
"""Replace the local *visible* place list with reviewed-for-demo candidates.

Existing rows are hidden, never deleted. Use --apply only after creating a DB backup.
"""
from __future__ import annotations

import argparse
import csv
import os
import re
from collections import Counter
from decimal import Decimal
from pathlib import Path

import pymysql


def normalize(text: str) -> str:
    return re.sub(r'\s+', ' ', text or '').strip()


def eligible(row: dict) -> bool:
    if row['review_status'] != 'NEEDS_REVIEW' or row['duplicate_group']:
        return False
    if not row['name'] or not row['address'] or not row['latitude'] or not row['longitude']:
        return False
    if any(word in row['source_status'] for word in ('폐업', '휴업', '취소', '말소')):
        return False
    if len(row['name']) > 50 or len(row['address']) > 100:
        return False
    try:
        lat, lon = Decimal(row['latitude']), Decimal(row['longitude'])
    except Exception:
        return False
    return Decimal('32') <= lat <= Decimal('39.5') and Decimal('124') <= lon <= Decimal('132')


def load_candidates(path: Path) -> list[dict]:
    with path.open(encoding='utf-8-sig', newline='') as stream:
        rows = [r for r in csv.DictReader(stream) if eligible(r)]
    keys = [(r['source'], r['source_id']) for r in rows]
    if len(keys) != len(set(keys)):
        raise ValueError('Duplicate source identity in candidate CSV')
    return rows


def find_or_create(cursor, table: str, name: str, cache: dict) -> int:
    key = (table, name)
    if key in cache:
        return cache[key]
    column = 'region_id' if table == 'region' else 'activity_category_id'
    if table == 'region':
        cursor.execute('SELECT region_id FROM region WHERE parent_region_id IS NULL AND name=%s ORDER BY region_id LIMIT 1', (name,))
    else:
        cursor.execute('SELECT activity_category_id FROM activity_category WHERE name=%s ORDER BY activity_category_id LIMIT 1', (name,))
    existing = cursor.fetchone()
    if existing:
        identity = existing[0]
    elif table == 'region':
        cursor.execute('INSERT INTO region (parent_region_id,code,name) VALUES (NULL,NULL,%s)', (name,))
        identity = cursor.lastrowid
    else:
        cursor.execute('INSERT INTO activity_category (name) VALUES (%s)', (name,))
        identity = cursor.lastrowid
    cache[key] = identity
    return identity


def activity_type(cursor, category_id: int, name: str, cache: dict) -> int:
    key = (category_id, name)
    if key not in cache:
        cursor.execute('SELECT activity_type_id FROM activity_type WHERE activity_category_id=%s AND name=%s ORDER BY activity_type_id LIMIT 1', key)
        existing = cursor.fetchone()
        if existing:
            cache[key] = existing[0]
        else:
            cursor.execute('INSERT INTO activity_type (activity_category_id,name) VALUES (%s,%s)', key)
            cache[key] = cursor.lastrowid
    return cache[key]


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--candidates', type=Path, required=True)
    parser.add_argument('--apply', action='store_true')
    args = parser.parse_args()
    rows = load_candidates(args.candidates)
    categories = Counter(c for row in rows for c in row['categories'].split('|'))
    print('eligible_demo_places', len(rows), 'categories', dict(categories))
    if not args.apply:
        print('dry_run_only; database unchanged')
        return
    database = os.environ.get('MYSQL_DATABASE')
    username = os.environ.get('MYSQL_USER')
    password = os.environ.get('MYSQL_PASSWORD')
    if not all((database, username, password)):
        parser.error('MYSQL_DATABASE, MYSQL_USER, MYSQL_PASSWORD must be set locally')
    conn = pymysql.connect(host='127.0.0.1', port=int(os.environ.get('MYSQL_PORT', '3306')),
                           user=username, password=password, database=database,
                           charset='utf8mb4', autocommit=False)
    try:
        with conn.cursor() as cursor:
            cursor.execute('SELECT DATABASE()')
            actual_db = cursor.fetchone()[0]
            if actual_db != database or database != 'outpick':
                raise RuntimeError('Refusing to write to a database other than local outpick')
            cursor.execute('SELECT COUNT(*) FROM place WHERE publish_status=1')
            old_visible = cursor.fetchone()[0]
            cursor.execute('UPDATE place SET publish_status=2 WHERE publish_status=1')
            cache, types = {}, {}
            inserted = reused = 0
            for row in rows:
                province = normalize(row['sido']) or normalize(row['address']).split(' ')[0]
                if not province: raise ValueError('Missing province')
                region_id = find_or_create(cursor, 'region', province, cache)
                cursor.execute('SELECT p.place_id FROM source_record s JOIN place p ON p.place_id=s.place_id '
                               'WHERE s.type=%s AND s.origin_id=%s ORDER BY s.source_record_id LIMIT 1',
                               (row['source'], row['source_id']))
                existing = cursor.fetchone()
                if existing:
                    place_id = existing[0]
                    cursor.execute('UPDATE place SET region_id=%s,name=%s,address=%s,latitude=%s,longitude=%s,'
                                   'publish_status=1,operation_status=%s WHERE place_id=%s',
                                   (region_id,row['name'],row['address'],row['latitude'],row['longitude'],'UNVERIFIED',place_id))
                    reused += 1
                else:
                    cursor.execute('INSERT INTO place (region_id,name,address,latitude,longitude,publish_status,operation_status) '
                                   'VALUES (%s,%s,%s,%s,%s,1,%s)',
                                   (region_id,row['name'],row['address'],row['latitude'],row['longitude'],'UNVERIFIED'))
                    place_id = cursor.lastrowid
                    source_url = 'https://www.data.go.kr/data/15101578/openapi.do' if row['source']=='TOUR_API' else None
                    cursor.execute('INSERT INTO source_record (place_id,type,origin_id,url,usage_terms_memo) '
                                   'VALUES (%s,%s,%s,%s,%s)',
                                   (place_id,row['source'],row['source_id'],source_url,
                                    'Local demo import. Current operation and public access are unverified.'))
                    inserted += 1
                for category in row['categories'].split('|'):
                    category_id = find_or_create(cursor, 'activity_category', category, cache)
                    type_id = activity_type(cursor, category_id, category, types)
                    cursor.execute('INSERT IGNORE INTO place_activity (place_id,activity_type_id,environment_type) '
                                   'VALUES (%s,%s,NULL)', (place_id,type_id))
            cursor.execute('SELECT COUNT(*) FROM place WHERE publish_status=1')
            visible = cursor.fetchone()[0]
            if visible != len(rows):
                raise RuntimeError(f'Expected {len(rows)} visible rows, got {visible}; rolling back')
        conn.commit()
        print(f'committed old_visible_hidden={old_visible} inserted={inserted} reused={reused} visible={visible}')
    except Exception:
        conn.rollback()
        raise
    finally:
        conn.close()


if __name__ == '__main__': main()
