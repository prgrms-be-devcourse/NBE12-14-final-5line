"""Exclusive benchmark database only. Store statement counters, never SQL literals/auth values."""
import sys, subprocess, json, pathlib
from bench import get,routes,authenticate

def sql(query):
    proc=subprocess.run(["docker","exec","-i","outpick-perf-7d7c809","sh","-c",
        'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql -uperf -Doutpick_perf -NBr --default-character-set=utf8mb4'],input=query,text=True,capture_output=True)
    if proc.returncode: raise RuntimeError(proc.stderr[:400])
    return proc.stdout.rstrip()
def inventory():
    tables="place place_activity place_activity_season place_price place_detail_fact place_operating_info review favorite place_import_candidate place_duplicate_alias".split()
    return {t:int(sql(f"select count(*) from {t}")) for t in tables} | {"published_flag":int(sql("select count(*) from place where publish_status=1")),
        "api_visible":int(__import__('bench').public('/places?size=1')['totalElements']),
        "flyway":sql("select version from flyway_schema_history where success and version is not null order by installed_rank desc limit 1")}
def measure(label,paths,cookie):
    marker=sql("SELECT MAX(TIMER_END) FROM performance_schema.events_statements_history_long")
    response=[get(p,cookie)[:3] for p in paths]
    if any(r[0]!=200 for r in response): raise RuntimeError(label)
    events=sql(f"""SELECT e.EVENT_NAME,round(e.TIMER_WAIT/1e9,4),e.ROWS_EXAMINED,e.ROWS_SENT,e.CREATED_TMP_TABLES,e.SORT_ROWS,LEFT(e.DIGEST,32)
       FROM performance_schema.events_statements_history_long e JOIN performance_schema.threads t USING(THREAD_ID)
       WHERE e.TIMER_START>{int(marker)} AND t.PROCESSLIST_USER='perf' AND t.PROCESSLIST_HOST NOT LIKE 'localhost%'
       AND e.EVENT_NAME IN ('statement/sql/select','statement/sql/update','statement/sql/insert','statement/sql/delete')
       ORDER BY e.TIMER_START""")
    data=[row.split('\t') for row in events.splitlines()]
    return dict(label=label,http=len(paths),bytes=sum(r[1] for r in response),sequential_http_ms=sum(r[2] for r in response),sql_count=len(data),sql_ms=round(sum(float(r[1]) for r in data),3),
        rows_examined=sum(int(r[2]) for r in data),rows_sent=sum(int(r[3]) for r in data),tmp_tables=sum(int(r[4]) for r in data),sort_rows=sum(int(r[5]) for r in data),events=data)
if __name__=="__main__":
    out=pathlib.Path(sys.argv[1]); out.mkdir(exist_ok=True,parents=True)
    endpoints,comparison,category=routes()
    cookie=authenticate(category)
    (out/'inventory.json').write_text(json.dumps(inventory(),indent=2))
    samples=[]
    for _ in range(3):
        for k,p in endpoints.items():
            samples.append(measure(k,[p],cookie if k in ('personal','favorites','interests') else ''))
        samples.append(measure('compare_three',comparison,''))
    (out/'sql_samples.json').write_text(json.dumps(samples,indent=1))
