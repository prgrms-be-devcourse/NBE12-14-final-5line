"""Summarize the raw/{before,after}/{matrix,isolated,pool} measurements beside this script."""
from pathlib import Path
import csv
import json
import math
import statistics as s
import sys

root = Path(sys.argv[2]) if len(sys.argv) > 2 else Path(__file__).resolve().parent
root.mkdir(parents=True, exist_ok=True)
raw = Path(sys.argv[1]) if len(sys.argv) > 1 else root / "raw"
def load(path):
    return json.loads(path.read_text())
def records(path):
    with path.open() as f:
        return list(csv.DictReader(f))
def percentile(items, p):
    return sorted(items)[max(0,math.ceil(len(items)*p)-1)]
def dump(name, rows):
    if rows:
        with (root/name).open("w") as f:
            w = csv.DictWriter(f, fieldnames=list(rows[0]))
            w.writeheader()
            w.writerows(rows)
def http_summary(times, codes, sizes, elapsed):
    return dict(n=len(times), avg=s.mean(times), p50=percentile(times,.50),
                p95=percentile(times,.95), p99=percentile(times,.99), max=max(times),
                rps=len(times)/elapsed, error_pct=100*sum(int(c)!=200 for c in codes)/len(times),
                avg_bytes=s.mean(sizes))
def window(path, lo, hi):
    return [r for r in records(path) if lo<=float(r['epoch_ms'])/1000<=hi] if path.exists() else []
http,resources,sql_rows=[],[],[]
for variant in ('before','after'):
    for case in ('matrix','isolated','pool'):
        run = raw/variant/case
        for path in sorted(run.glob('[0-9]*/*.csv')):
            if not path.stem.startswith(('stress','scale','recommendation')): continue
            rows = records(path)
            if not rows: continue
            blocks = [(path.stem,rows)]
            if path.stem=='recommendation':
                blocks += [('repeat-'+str(i),[r for r in rows if int(r['repeat'])==i]) for i in (1,2,3)]
            for phase,block in blocks:
                t=[float(r['epoch_s']) for r in block]
                lo=min(t)-float(block[0]['ms'])/1000
                hi=max(t)
                ident=dict(variant=variant,case=case,places=int(path.parent.name),phase=phase)
                if phase==path.stem and path.with_suffix('.json').exists():
                    summary=load(path.with_suffix('.json'))['summary']
                else:
                    summary={'popular':http_summary([float(r['ms']) for r in block],[r['status'] for r in block],[int(r['bytes']) for r in block],hi-lo)}
                http.extend(dict(**ident,endpoint=k,**v) for k,v in summary.items())
                jvm=window(run/'jvm.csv',lo,hi)
                pool=window(run/'pool.csv',lo,hi)
                db=window(run/'mysql_resources.csv',lo,hi)
                if len(jvm)<2: continue
                def delta(items,key):
                    return float(items[-1][key])-float(items[0][key])
                def mean_timer(total,count):
                    return delta(pool,total)/delta(pool,count) if len(pool)>=2 and delta(pool,count)>0 else None
                db_time=delta(db,'epoch_ms')/1000 if len(db)>=2 else 0
                resources.append(dict(**ident,seconds=(hi-lo),
                    mysql_cores=delta(db,'cpu_us')/1e6/db_time if db_time else None,
                    mysql_read_mib=delta(db,'read_bytes')/2**20 if db_time else None,
                    mysql_write_mib=delta(db,'written_bytes')/2**20 if db_time else None,
                    mysql_sample_seconds=db_time,
                    jvm_cpu_cores=delta(jvm,'process_cpu_ns')/(delta(jvm,'epoch_ms')*1e6),
                    heap_peak_mib=max(int(x['heap_used_bytes']) for x in jvm)/2**20,
                    gc_count=delta(jvm,'gc_count'),gc_ms=delta(jvm,'gc_ms'),
                    active_peak=max(int(x['active']) for x in jvm), waiting_peak=max(int(x['waiting']) for x in jvm),
                    acquire_ms=mean_timer('acquire_total_ms','acquisitions'), usage_ms=mean_timer('usage_total_ms','returns')))
        for path in sorted(run.glob('[0-9]*/*.json')):
            if path.stem in ('comparison_sql','sql_scaling','slice_sql'):
                values=load(path)
            elif path.stem=='resource_window':
                values=load(path)['sequential_calls']
            else: continue
            for i,v in enumerate(values,1):
                sql_rows.append(dict(variant=variant,case=case,places=int(path.parent.name),sample=path.stem,seq=i,
                    **{k:v[k] for k in ('label','http','bytes','sql_count','sql_ms','rows_examined','sort_rows','tmp_tables')}))
dump('http_summary.csv',http)
dump('resource_summary.csv',resources)
dump('sql_summary.csv',sql_rows)

# Per-command JDBC and actual Spring transaction timers come from an extra
# instrumented run. Keep this series distinct from the original workload KPI.
driver_rows = []
for variant in ("before", "after"):
    run = raw / variant / "driver"
    for path in sorted((run / "692").glob("stress-*.csv")):
        events = records(path)
        if not events:
            continue
        lo = min(float(r["epoch_s"]) - float(r["ms"]) / 1000 for r in events)
        hi = max(float(r["epoch_s"]) for r in events)
        counter = window(run / "driver.csv", lo, hi)
        if len(counter) < 2:
            continue
        a, b = counter[0], counter[-1]
        def change(key):
            return float(b[key]) - float(a[key])
        commands = int(change("commands"))
        tx = int(change("transactions"))
        if not commands or not tx:
            raise ValueError(f"Missing driver/transaction observations for {variant} {path.stem}")
        stage = load(path.with_suffix(".json"))
        driver_rows.append(dict(variant=variant, vu=stage["vu"], stopped=stage["stopped"],
            window_seconds=change("epoch_ms") / 1000, commands=commands,
            driver_ms_per_command=change("driver_total_ms") / commands,
            completed_transactions=tx, spring_ms_per_transaction=change("transaction_total_ms") / tx))
dump("driver_summary.csv", driver_rows)
