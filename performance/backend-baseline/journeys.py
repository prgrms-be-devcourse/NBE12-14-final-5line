"""Read-only, repeated isolated comparison journeys, resource profiles and database lock counters."""
import sys,pathlib,concurrent.futures as cf,time,json
from bench import routes,authenticate,get,phase
from dbprobe import sql
out=pathlib.Path(sys.argv[1]);out.mkdir(parents=True,exist_ok=True)
guard=pathlib.Path(sys.argv[2])
endpoints,comparisons,category=routes()
cookie=authenticate(category)
rows=[]
with cf.ThreadPoolExecutor(max_workers=3) as pool:
    for i in range(12):
        if guard.exists():raise RuntimeError("pressure guard")
        start=time.perf_counter()
        groups=[list(pool.map(get,comparisons[j:j+3])) for j in range(0,9,3)]
        results=[r for group in groups for r in group]
        rows.append(dict(n=i+1,wall_ms=round((time.perf_counter()-start)*1000,3),payload=sum(r[1] for r in results),ok=all(r[0]==200 for r in results)))
(out/'comparison_journeys.json').write_text(json.dumps(rows,indent=2))
for k,path in endpoints.items():
    if not phase(out,'profile-'+k,1,3,[(k,path)],cookie,guard,.025):break
(out/'locks.json').write_text(json.dumps(sql("SHOW GLOBAL STATUS WHERE Variable_name IN ('Innodb_deadlocks','Innodb_row_lock_waits','Innodb_row_lock_time','Max_used_connections','Threads_running')").splitlines(),indent=2))
