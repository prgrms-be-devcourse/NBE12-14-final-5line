"""Read only from the dedicated baseline fixture. Save compact public result fingerprints."""
import concurrent.futures
import csv
import hashlib
import json
from pathlib import Path
import sys
import time

from bench import get, public, routes
from dbprobe import inventory, measure, sql

out, variant, mode = Path(sys.argv[1]), sys.argv[2], sys.argv[3]
endpoints, compare, _ = routes()

def save(name, value):
    (out / (name + ".json")).write_text(json.dumps(value, indent=2, ensure_ascii=False))

if mode == "parity":
    save("inventory", inventory())
    samples = {}
    for key in ("list", "category", "region", "keyword", "distance", "map"):
        pages = []
        for number in (0, 1, 10):
            path = endpoints[key]
            data = public(path + ("&" if "?" in path else "?") + "page=" + str(number))
            pages.append([data["totalElements"], [p["id"] for p in data["items"]]])
        samples[key] = pages
    save("parity", samples)
elif mode == "compare":
    paths = compare if variant == "before" else compare[:3]
    for p in paths:
        public(p)
    save("comparison_sql", [measure("compare", paths, "") for _ in range(3)])
    rows = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        for _ in range(12):
            start = time.monotonic()
            results = [res for i in range(0, len(paths), 3) for res in pool.map(get, paths[i:i+3])]
            assert all(r[0] == 200 for r in results)
            rows.append([1000*(time.monotonic()-start), sum(r[1] for r in results)])
    save("comparison_ms_bytes", rows)
elif mode == "isolated":
    path = endpoints["popular"]
    code, size, elapsed, _ = get(path)
    assert code == 200
    save("first_recommendation", {"ms":elapsed,"bytes":size})
    for _ in range(10):
        public(path)
    with (out/"recommendation.csv").open("x") as f:
        writer = csv.writer(f)
        writer.writerow(["repeat","epoch_s","ms","status","bytes","result_hash"])
        slow = 0
        for repeat in range(3):
            for _ in range(60):
                status, size, ms, body = get(path)
                slow = slow + 1 if ms > 3000 else 0
                writer.writerow([repeat+1, time.time(), ms, status, size, hashlib.sha256(body).hexdigest()])
                f.flush()
                if status != 200 or slow >= 3 or (out.parent/"pressure.stop").exists():
                    raise RuntimeError("stopped isolated single-user sampling at protection threshold")
                time.sleep(.025)
    save("ranking", public(path))

if mode == "isolated":
    # Authenticated connections and non-fixture databases are never inspected.
    import subprocess
    def resource_sample():
        cmd = ["docker", "exec", "outpick-perf-7d7c809", "sh", "-c",
               "cat /sys/fs/cgroup/cpu.stat /sys/fs/cgroup/io.stat"]
        return {"time": time.time(), "cgroup":subprocess.check_output(cmd,text=True).splitlines(),
                "mysql":sql("SHOW GLOBAL STATUS WHERE Variable_name IN ('Innodb_data_read','Innodb_data_written','Innodb_buffer_pool_read_requests','Innodb_buffer_pool_reads','Threads_running')").splitlines(),
                "transactions":sql("SELECT COUNT_STAR, ROUND(SUM_TIMER_WAIT/1e9,2) FROM performance_schema.events_transactions_summary_by_account_by_event_name WHERE USER='perf' AND HOST NOT IN ('localhost','127.0.0.1')").splitlines()}
    start = resource_sample()
    calls = [measure(k, [endpoints[k]], "") for _ in range(3) for k in ("list","distance","map","popular","keyword")]
    end = resource_sample()
    save("slice_sql", [measure(k,[endpoints[k]+("&" if "?" in endpoints[k] else "?")+"includeTotal=false"],"") for _ in range(3) for k in ("list","map")])
    save("resource_window", {"start":start, "end":end,"sequential_calls":calls})
    # Replay the CTE as a read-only SELECT on the fixture. Only store the execution plan.
    marker=int(sql("SELECT MAX(TIMER_END) FROM performance_schema.events_statements_history_long"))
    public(endpoints["popular"])
    captured=sql(f"""SELECT HEX(e.SQL_TEXT) FROM performance_schema.events_statements_history_long e
        JOIN performance_schema.threads t USING(THREAD_ID) WHERE e.TIMER_START>{marker}
        AND t.PROCESSLIST_USER='perf' AND t.PROCESSLIST_HOST NOT LIKE 'localhost%'
        AND UPPER(e.SQL_TEXT) LIKE 'WITH FAVORITES%' ORDER BY e.TIMER_START LIMIT 1""")
    if captured:
        query=bytes.fromhex(captured).decode()
        save("recommendation_plan", sql("EXPLAIN ANALYZE "+query))
    save("place_index",sql("SHOW TABLE STATUS LIKE 'place'").splitlines())
    # Same 1000 name and coordinate updates on each variant. Separate SQL timing, always roll back.
    timings=[]
    for _ in range(5):
        timing=sql("""START TRANSACTION;
        SET @begin_ts=NOW(6);
        UPDATE place SET name=CONCAT('측정',place_id),latitude=latitude+0.0000001
        WHERE place_id BETWEEN 100001 AND 101000;
        SELECT TIMESTAMPDIFF(MICROSECOND,@begin_ts,NOW(6))/1000;
        ROLLBACK;""")
        timings.append(float(timing))
    save("index_update_ms",timings)

if mode == "indexes":
    # The runner owns this database and destroys it afterwards. Change optimizer visibility only here.
    import os
    import subprocess
    if sql("SELECT DATABASE()").strip() != "outpick_perf":
        raise RuntimeError("expected isolated database")
    code, size, elapsed, _ = get(endpoints["popular"])
    assert code == 200
    save("first_recommendation", {"ms":elapsed, "bytes":size})
    if variant == "after":
        outcomes = {}
        for visibility in ("INVISIBLE", "VISIBLE"):
            for index in ("ix_place_public_name", "ix_place_public_coordinates"):
                sql("ALTER TABLE place ALTER INDEX "+index+" "+visibility)
            target = out/visibility.lower()
            target.mkdir()
            for key in ("list", "map", "distance", "keyword"):
                public(endpoints[key])
            public_plans = Path(os.environ["PYTHONPATH"])/"public_plans.py"
            subprocess.run([sys.executable, str(public_plans), str(target)], check=True)
            outcomes[visibility] = [measure(k, [endpoints[k]], "") for _ in range(3)
                                    for k in ("list", "map", "distance", "keyword")]
        save("index_ablation", outcomes)
