"""Recover SELECT plans from public fixture requests only; do not export SQL text."""
import json, pathlib,sys
from dbprobe import sql
from bench import get,routes
out=pathlib.Path(sys.argv[1])
endpoints,_,_=routes()
plans={}
for k in ('list','region','map','distance','keyword','category'):
    start=int(sql('SELECT MAX(TIMER_END) FROM performance_schema.events_statements_history_long'))
    assert get(endpoints[k])[0]==200
    # HEX prevents embedded newlines from breaking the extraction. No auth/cookies in these calls.
    texts=sql(f"""SELECT HEX(SQL_TEXT) FROM performance_schema.events_statements_history_long e
    JOIN performance_schema.threads t USING(THREAD_ID) WHERE e.TIMER_START>{start} AND t.PROCESSLIST_USER='perf'
    AND t.PROCESSLIST_HOST NOT LIKE 'localhost%' AND e.EVENT_NAME='statement/sql/select' ORDER BY e.TIMER_START""")
    plans[k]=[]
    for line in texts.splitlines():
        q=bytes.fromhex(line).decode()
        if not q.lower().startswith('select ') or '?' in q or ';' in q: continue
        try: plans[k].append(sql('EXPLAIN ANALYZE '+q))
        except RuntimeError: plans[k].append('statement text truncated or unavailable')
(out/'public_sql_plans.json').write_text(json.dumps(plans,ensure_ascii=False,indent=1))
