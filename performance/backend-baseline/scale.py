"""Append generated fixtures only inside the disposable benchmark container."""
import sys, pathlib, json
from dbprobe import sql,inventory
target=int(sys.argv[1])
if target not in (1000,10000,50000): raise ValueError(target)
if sql("SELECT DATABASE()")!="outpick_perf": raise RuntimeError("bench database required")
base=int(sql("SELECT COUNT(*) FROM place WHERE place_id<100000"))
old=int(sql("SELECT COUNT(*) FROM place"))
if old>target or base!=692: raise RuntimeError("unexpected starting inventory")
# Cycle through existing public locations and activities. Spread repeated locations by <1km.
# One row in 20 is popular, generating 8 responses instead of 1. Only fixture identities participate.
if old<target:
    sql(f"""
SET SESSION cte_max_recursion_depth=50010;
START TRANSACTION;
CREATE TEMPORARY TABLE templates AS
SELECT ROW_NUMBER() OVER(ORDER BY p.place_id) rn,p.region_id,p.latitude,p.longitude,MIN(a.activity_type_id) tid
FROM place p JOIN place_activity a USING(place_id) JOIN activity_type t USING(activity_type_id)
WHERE p.place_id<100000 AND p.publish_status=1 AND p.latitude IS NOT NULL AND t.name IN ('스키','눈썰매','레일바이크','루지','중력 레이싱','워터파크','아이스스케이팅','해수욕장')
GROUP BY p.place_id;
SET @nt=(SELECT COUNT(*) FROM templates);
CREATE TEMPORARY TABLE nums (n INT PRIMARY KEY);
INSERT INTO nums WITH RECURSIVE r(n) AS (SELECT {old-base+1} UNION ALL SELECT n+1 FROM r WHERE n<{target-base}) SELECT n FROM r;
INSERT INTO place(place_id,region_id,name,latitude,longitude,publish_status)
SELECT 100000+n,region_id,CONCAT(IF(n%10=0,'성능리조트','성능시설'), LPAD(n,5,'0')),latitude+(n%9)*0.0008,longitude-(n%7)*0.0008,IF(n%13=0,0,1)
FROM nums JOIN templates ON rn=1+MOD(n,@nt);
INSERT INTO place_activity(place_id,activity_type_id,environment_type)
SELECT 100000+n,tid,IF(n%4=0,'INDOOR','OUTDOOR') FROM nums JOIN templates ON rn=1+MOD(n,@nt);
INSERT INTO place_activity_season(place_activity_id,season)
SELECT place_activity_id,IF(n%2=0,'WINTER','SUMMER') FROM nums JOIN place_activity ON place_id=100000+n WHERE n%3<>0;
INSERT INTO place_operating_info(place_id,operating_hours,collected_at)
SELECT 100000+n,'synthetic hours',NOW() FROM nums WHERE n%3=0;
INSERT INTO place_price(place_id,price_kind,amount_krw,source_kind,verification_status,verified_at,source_url)
SELECT 100000+n,'ADMISSION',10000+500*(n%40),'OFFICIAL','VERIFIED',NOW(),'https://example.invalid/fixture' FROM nums WHERE n%4=0;
CREATE TEMPORARY TABLE fanout(k INT PRIMARY KEY);
INSERT INTO fanout VALUES(1),(2),(3),(4),(5),(6),(7),(8);
INSERT INTO user(user_id,nickname,social_provider,social_subject,role,status,created_at,updated_at)
SELECT 200000+k,CONCAT('bench-fixture-',k),'google',CONCAT('synthetic-fixture-',k),'USER','ACTIVE',NOW(),NOW() FROM fanout WHERE NOT EXISTS (SELECT 1 FROM user WHERE user_id=200000+k);
INSERT INTO review(place_id,user_id,content,created_at,updated_at)
SELECT 100000+n,200000+k,'fixture',NOW(),NOW() FROM nums JOIN fanout ON k<=IF(n%20=0,8,1) WHERE n%5=0;
INSERT INTO favorite(place_id,user_id)
SELECT 100000+n,200000+k FROM nums JOIN fanout ON k<=IF(n%20=0,8,1) WHERE n%4=0;
COMMIT;
ANALYZE TABLE place,place_activity,place_activity_season,place_price,review,favorite;
""")
out=pathlib.Path(sys.argv[2]);out.mkdir(parents=True,exist_ok=True)
(out/"inventory.json").write_text(json.dumps(inventory(),indent=2))
