"""Build a reviewable local seed from source snapshots and apply it to local MySQL."""
import argparse, csv, html, json, os, re, sys
from datetime import datetime
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urlparse

import pymysql
sys.path.insert(0, 'data-collection/scripts')
from replace_local_places import load_candidates

ROOT=Path('data-collection')
SOURCE='https://www.data.go.kr/data/15101578/openapi.do'
HEADERS=['source','source_id','name','description','homepage','environment','seasons','operating_hours','rest_days','fee_info','phone','image_url','image_license','source_file']
class Plain(HTMLParser):
    def __init__(self): super().__init__(); self.parts=[]; self.block=False
    def handle_starttag(self,tag,attrs):
        if tag in ('script','style'):self.block=True
        if tag in ('br','p','div'):self.parts.append(' ')
    def handle_endtag(self,tag):
        if tag in ('script','style'):self.block=False
        if tag in ('p','div'):self.parts.append(' ')
    def handle_data(self,data):
        if not self.block:self.parts.append(data)
def clean(value):
    if not value:return ''
    p=Plain();p.feed(str(value));return re.sub(r'\s+',' ',html.unescape(''.join(p.parts))).strip()
def field(data,*names):
    for name in names:
        value=clean(data.get(name,''))
        if value:return value
    return ''
def valid_url(value,maxlen=100):
    if not value:return ''
    match=re.search(r'https?://[^\s<>"\']+',html.unescape(value))
    if not match:return ''
    url=match.group(0).rstrip('.,;)]')
    parsed=urlparse(url)
    return url if len(url)<=maxlen and parsed.hostname and not parsed.username and parsed.scheme in ('https','http') else ''
def item(path):
    if not path.exists():return {}
    obj=json.loads(path.read_text(encoding='utf-8'))
    items=(obj.get('response',{}).get('body',{}).get('items') or {}).get('item',[])
    if isinstance(items,dict):return items
    return items[0] if items else {}
def category_environment(row,source_type):
    name=row['name']; cats=row['categories'].split('|'); value=''
    if source_type=='실내인공암벽장':return 'INDOOR'
    if source_type=='실외인공암벽장':return 'OUTDOOR'
    if '실내' in name:return 'INDOOR'
    if '실외' in name:return 'OUTDOOR'
    if '해수욕장' in cats:return 'OUTDOOR'
    if any(c in cats for c in ('패러글라이딩·실내 스카이다이빙',)):
        if '패러글라이딩' in name:return 'OUTDOOR'
        if '스카이다이빙' in name:return 'INDOOR'
    return value
def seasons_from_text(value):
    # Only explicit seasonal operation text is translated; dates of opening in a past year are not seasons.
    mapping={'봄':'SPRING','여름':'SUMMER','가을':'AUTUMN','겨울':'WINTER'}
    found=[code for word,code in mapping.items() if word in value]
    if '동절기 개장' in value or '동절기' == value or '동계시즌' == value:found.append('WINTER')
    if '하절기' in value:found.append('SUMMER')
    if '연중개장' in value or '연중무휴' in value:found=list(mapping.values())
    match=re.search(r'(?:매년\s*)?(\d{1,2})\s*월\s*[~\-]\s*(\d{1,2})\s*월',value)
    if match:
        start,end=map(int,match.groups())
        if 1<=start<=12 and 1<=end<=12:
            months=list(range(start,end+1)) if start<=end else list(range(start,13))+list(range(1,end+1))
            seasons={m: ('WINTER' if m in (12,1,2) else 'SPRING' if m in (3,4,5) else 'SUMMER' if m in (6,7,8) else 'AUTUMN') for m in months}
            found.extend(seasons.values())
    return '|'.join(code for code in mapping.values() if code in found)
def build():
    eligible=load_candidates(ROOT/'processed/nationwide-20261126/all_source_candidates.csv')
    local={r['candidate_id']:r for r in csv.DictReader(open(ROOT/'processed/local-20261126/all_candidates.csv',encoding='utf-8-sig'))}
    result=[]
    for row in eligible:
        source=row['source'];cid=row['source_id']; common={};intro={};local_row={}
        if source=='TOUR_API':
            folder=ROOT/'raw/tour-details';common=item(folder/f'{cid}-common.json');intro=item(folder/f'{cid}-intro.json')
            if str(common.get('contenttypeid','')) not in ('12','28'):
                continue
            if common and str(common.get('contentid'))!=cid:raise ValueError('Source ID mismatch')
            if intro and str(intro.get('contentid'))!=cid:raise ValueError('Intro ID mismatch')
            description=field(common,'overview');homepage=valid_url(common.get('homepage',''))
            hours=field(intro,'usetimeleports','usetime','usetimeculture','opentimefood')
            rest=field(intro,'restdateleports','restdate','restdateculture','restdatefood')
            fee=field(intro,'usefeeleports','usefee','usefeeculture')
            phone=field(intro,'infocenterleports','infocenter','infocenterculture','infocenterfood') or field(common,'tel')
            season=seasons_from_text(field(intro,'useseason','openperiod') or (field(intro,'opendate') if '매년' in field(intro,'opendate') else ''))
            image=common.get('firstimage','');lic=common.get('cpyrhtDivCd','')
            u=urlparse(image)
            if not (lic in ('Type1','Type3') and u.scheme=='https' and u.hostname=='tong.visitkorea.or.kr' and not u.query and not u.fragment and re.fullmatch(r'/cms/resource/\d+/[A-Za-z0-9_-]+\.(?:jpg|jpeg|png|webp|gif)',u.path,re.I)):
                image='';lic=''
            source_file=f'{cid}-common.json + {cid}-intro.json'
        else:
            local_row=local.get(cid)
            if not local_row:raise ValueError('Local source ID mismatch')
            description=(f"전국 공공체육시설 현황(2026년 7월)에 "
                         f"{local_row['source_type']}으로 분류된 시설입니다. "
                         f"자료상 주소는 {row['address']}입니다. "
                         "현재 운영 여부와 일반인 이용 가능 여부는 확인되지 않았습니다.")
            homepage=valid_url(local_row.get('homepage',''))
            hours=rest=fee=season=image=lic=''
            phone=clean(local_row.get('phone',''))[:100]
            source_file=local_row['source_file']
        result.append({'source':source,'source_id':cid,'name':row['name'],'description':description[:16000],
            'homepage':homepage,'environment':category_environment(row,local_row.get('source_type','')),
            'seasons':season,'operating_hours':hours[:10000],'rest_days':rest[:10000],
            'fee_info':fee[:10000],'phone':phone[:100],'image_url':image,'image_license':lic,'source_file':source_file})
    return result
def write_seed(rows,path):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('w',newline='',encoding='utf-8-sig') as f:
        w=csv.DictWriter(f,fieldnames=HEADERS);w.writeheader();w.writerows(rows)
def apply(rows):
    db=os.environ.get('MYSQL_DATABASE'); user=os.environ.get('MYSQL_USER');pwd=os.environ.get('MYSQL_PASSWORD')
    if db!='outpick' or not user or not pwd:raise RuntimeError('Local outpick DB credentials required')
    conn=pymysql.connect(host='127.0.0.1',port=int(os.environ.get('MYSQL_PORT','3306')),user=user,password=pwd,database=db,charset='utf8mb4',autocommit=False)
    counts={k:0 for k in ('description','homepage','environment','season','operating','image')}
    try:
        with conn.cursor() as cur:
            cur.execute("SHOW COLUMNS FROM place_operating_info LIKE 'fee_info'")
            if not cur.fetchone():raise RuntimeError('Flyway V20 must run before import')
            # Exact source IDs whose official type is gallery, restaurant, or lodging.
            for source_id in ('2591878','2866315','2580971','2849089'):
                cur.execute("UPDATE place p JOIN source_record s ON s.place_id=p.place_id SET p.publish_status=2 "
                            "WHERE s.type='TOUR_API' AND s.origin_id=%s AND p.publish_status=1",(source_id,))
            for row in rows:
                cur.execute('SELECT p.place_id,s.source_record_id,p.name FROM source_record s JOIN place p ON p.place_id=s.place_id WHERE s.type=%s AND s.origin_id=%s AND p.publish_status=1 ORDER BY s.source_record_id LIMIT 1',(row['source'],row['source_id']))
                found=cur.fetchone()
                if not found or found[2]!=row['name']:raise RuntimeError(f'Published source mismatch: {row["source"]}:{row["source_id"]}')
                place_id,source_record_id,_=found
                if row['description'] or row['homepage']:
                    cur.execute('UPDATE place SET introduce=COALESCE(NULLIF(introduce,\'\'),NULLIF(%s,\'\')),homepage=COALESCE(NULLIF(homepage,\'\'),NULLIF(%s,\'\')) WHERE place_id=%s',(row['description'],row['homepage'],place_id))
                    counts['description']+=bool(row['description']);counts['homepage']+=bool(row['homepage'])
                if row['environment']:
                    cur.execute('UPDATE place_activity SET environment_type=COALESCE(environment_type,%s) WHERE place_id=%s',(row['environment'],place_id));counts['environment']+=1
                if row['seasons']:
                    for season in row['seasons'].split('|'):
                        cur.execute('INSERT IGNORE INTO place_activity_season(place_activity_id,season) SELECT place_activity_id,%s FROM place_activity WHERE place_id=%s',(season,place_id))
                    counts['season']+=1
                if row['source']=='TOUR_API':
                    cur.execute('INSERT IGNORE INTO tour_api_import(content_id,place_id,source_record_id,collected_at) VALUES(%s,%s,%s,NOW())',(row['source_id'],place_id,source_record_id))
                cur.execute('SELECT place_id FROM place_operating_info WHERE place_id=%s',(place_id,))
                existing_info=cur.fetchone()
                if not existing_info and any(row[k] for k in ('operating_hours','rest_days','fee_info','phone')):
                    cur.execute('INSERT INTO place_operating_info(place_id,source_content_id,operating_hours,rest_days,fee_info,contact_phone,source_url,collected_at,verification_status,review_note) VALUES(%s,%s,%s,%s,%s,%s,%s,NOW(),\'UNVERIFIED\',%s)',
                        (place_id,row['source_id'] if row['source']=='TOUR_API' else None,row['operating_hours'] or None,row['rest_days'] or None,row['fee_info'] or None,row['phone'] or None,SOURCE if row['source']=='TOUR_API' else None,'자동 수집 자료입니다. 방문 전 공식 안내로 운영 여부·시간·요금을 확인하세요.'))
                    counts['operating']+=1
                if row['image_url']:
                    cur.execute('INSERT IGNORE INTO place_representative_image(place_id,url,attribution,source_url,license_type,verified_at) VALUES(%s,%s,%s,%s,%s,NOW())',
                        (place_id,row['image_url'],'한국관광공사 TourAPI 제공 · '+row['name'],SOURCE,row['image_license']))
                    counts['image']+=1
            cur.execute("DELETE FROM place_operating_info WHERE verification_status='UNVERIFIED' "
                        "AND review_note=%s AND operating_hours IS NULL AND rest_days IS NULL "
                        "AND fee_info IS NULL AND contact_phone IS NULL",
                        ('자동 수집 자료입니다. 방문 전 공식 안내로 운영 여부·시간·요금을 확인하세요.',))
        conn.commit()
        print('applied',counts)
    except Exception:
        conn.rollback();raise
    finally:conn.close()
def report(rows):
    path=ROOT/'reports/place-detail-missing-20261126.csv';path.parent.mkdir(parents=True,exist_ok=True)
    fields=['description','homepage','environment','seasons','operating_hours','rest_days','fee_info','phone','image_url']
    with path.open('w',newline='',encoding='utf-8-sig') as f:
        w=csv.writer(f);w.writerow(['source','source_id','name','missing_fields'])
        for row in rows:w.writerow([row['source'],row['source_id'],row['name'],'|'.join(k for k in fields if not row[k])])
    print('rows',len(rows),'missing_counts',{k:sum(not r[k] for r in rows) for k in fields})
    print('missing_report',path)
if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--apply',action='store_true');p.add_argument('--build-seed',action='store_true');a=p.parse_args()
    seed=ROOT/'seed/place-details-20261126.csv'
    if a.build_seed:
        rows=build();write_seed(rows,seed)
    else:
        with seed.open(encoding='utf-8-sig',newline='') as f:rows=list(csv.DictReader(f))
    report(rows)
    if a.apply:apply(rows)
