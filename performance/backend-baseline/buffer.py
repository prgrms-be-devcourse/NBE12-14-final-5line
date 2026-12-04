"""Run immediately after an isolated InnoDB restart with buffer-pool restore disabled."""
import json,pathlib,sys,time
from dbprobe import sql
def counters():
    return {k:int(v) for k,v in [s.split('\t') for s in sql("SHOW GLOBAL STATUS WHERE Variable_name IN ('Innodb_buffer_pool_read_requests','Innodb_buffer_pool_reads')").splitlines()]}
out=pathlib.Path(sys.argv[1])
assert sql('SELECT @@innodb_buffer_pool_load_at_startup')=='0'
rows=[]
for i in range(6):
    before=counters()
    start=time.perf_counter()
    # Equivalent per-page count branch for a map viewport.
    result=sql("""EXPLAIN ANALYZE SELECT COUNT(*) FROM place p WHERE publish_status=1 AND latitude BETWEEN 37 AND 38 AND longitude BETWEEN 127 AND 129 AND EXISTS
        (SELECT 1 FROM place_activity a JOIN activity_type t USING(activity_type_id) JOIN activity_category c USING(activity_category_id)
        WHERE a.place_id=p.place_id AND t.name IN ('스키','눈썰매','워터파크','아이스스케이팅','해수욕장','레일바이크','루지','중력 레이싱')
        AND c.name IN ('스키','눈썰매','워터파크','아이스스케이팅','해수욕장','루지·레일바이크·중력 레이싱'))""")
    after=counters()
    rows.append(dict(run=i+1,plan_root=result.splitlines()[0],docker_client_ms=round((time.perf_counter()-start)*1000,3),delta={k:after[k]-v for k,v in before.items()}))
(out/'buffer.json').write_text(json.dumps(rows,ensure_ascii=False,indent=2))
