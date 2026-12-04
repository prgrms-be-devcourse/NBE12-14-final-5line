#!/usr/bin/env bash
# Run each variant serially. Every invocation creates its own disposable MySQL volume.
set -eu -o pipefail
variant=${1:?before or after}
here=$(cd "$(dirname "$0")" && pwd)
base=${BASELINE_DIR:-"$here/../backend-baseline"}
repo=$(git -C "$base" rev-parse --show-toplevel)
out=$(mktemp -d "${TMPDIR:-/tmp}/outpick-opt-$variant.XXXXXXXX")
chmod 700 "$out"
echo "run=$out"
commit=7d7c809ef4d2685ca7becceca173602913eee2e7
mkdir "$out/src" "$out/shared"
case "$variant" in
before) git -C "$repo" archive "$commit" backend | tar -x -C "$out/src";;
after) rsync -a --exclude='build/' --exclude='.gradle/' --exclude='.env*' --exclude='uploads/' "$repo/backend/" "$out/src/backend/";;
*) exit 2;;
esac
if [[ "${2:-all}" == pool || "${2:-all}" == driver ]]; then
    meter_dir="$out/src/backend/src/main/java/com/outpick/measurement"
    mkdir -p "$meter_dir"
    cp "$here/PoolMonitor.java" "$meter_dir/"
fi
driver_url=
if [ "${2:-all}" = driver ]; then
    cp "$here/DriverTimer.java" "$here/TransactionTimer.java" "$meter_dir/"
    # Connector/J already exists at runtime. Compile the observer only inside this disposable copy.
    echo 'dependencies { compileOnly("com.mysql:mysql-connector-j") }' >> "$out/src/backend/build.gradle.kts"
    driver_url='--spring.datasource.url=jdbc:mysql://127.0.0.1:13429/outpick_perf?queryInterceptors=com.outpick.measurement.DriverTimer'
fi
gradle -p "$out/src/backend" --offline bootJar > "$out/build.log" 2>&1
export MYSQL_DATABASE=outpick_perf MYSQL_USER=perf MYSQL_PASSWORD MYSQL_ROOT_PASSWORD
MYSQL_PASSWORD=$(openssl rand -hex 24)
MYSQL_ROOT_PASSWORD=$(openssl rand -hex 24)
container=outpick-perf-7d7c809
if docker inspect "$container" >/dev/null 2>&1 || lsof -nP -iTCP:18429 -sTCP:LISTEN >/dev/null; then exit 2; fi
docker run -d --name "$container" --cpus 2 --memory 1200m -p 127.0.0.1:13429:3306 -e MYSQL_DATABASE -e MYSQL_USER -e MYSQL_PASSWORD -e MYSQL_ROOT_PASSWORD mysql:8.4.13 --innodb-buffer-pool-size=268435456 --performance-schema=ON --performance-schema-max-sql-text-length=32768 --performance-schema-consumer-events-statements-history-long=ON >/dev/null
app_pid=; monitor_pid=
cleanup(){
    touch "$out/monitor.stop"
    if [ -n "$monitor_pid" ]; then wait "$monitor_pid" 2>/dev/null || true; fi
    if [ -n "$app_pid" ]; then kill "$app_pid" 2>/dev/null || true; wait "$app_pid" 2>/dev/null || true; fi
    docker rm -fv "$container" >/dev/null
}
trap cleanup EXIT
for i in {1..120}; do
    if docker exec "$container" sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -h127.0.0.1 -uperf -Doutpick_perf -e "SELECT 1"' >/dev/null 2>&1; then break; fi
    sleep 1
done
docker exec "$container" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -e "GRANT SELECT ON performance_schema.* TO perf"'
jar=$(find "$out/src/backend/build/libs" -name '*.jar' ! -name '*-plain.jar' | head -1)
start_app(){
    (cd "$out" && exec env -i PATH="$PATH" HOME="$HOME" MYSQL_HOST=127.0.0.1 MYSQL_PORT=13429 MYSQL_DATABASE="$MYSQL_DATABASE" MYSQL_USER="$MYSQL_USER" MYSQL_PASSWORD="$MYSQL_PASSWORD" java -Xms256m -Xmx768m -XX:ActiveProcessorCount=4 -jar "$jar" --spring.profiles.active=local --spring.datasource.hikari.register-mbeans=true --server.address=127.0.0.1 --server.port=18429 ${driver_url:+"$driver_url"}) >"$out/app.log" 2>&1 &
    app_pid=$!
    for i in {1..180}; do
        kill -0 "$app_pid" || return 1
        if grep -q 'Started .*Application' "$out/app.log"; then return; fi
        sleep 1
    done
    return 1
}
start_app
java "$base/Monitor.java" "$app_pid" "$out" >"$out/jvm.csv" &
monitor_pid=$!
for i in {1..30}; do grep -q '^epoch_ms' "$out/jvm.csv" && break; sleep 1; done
grep -q '^epoch_ms' "$out/jvm.csv"
guard="$out/pressure.stop"
export PYTHONDONTWRITEBYTECODE=1 PYTHONPATH="$base"
run_stress(){
    protected_stop=false
    if python3 "$base/bench.py" stress "$dest" --public-only --guard "$guard"; then
        return 0
    fi
    # A protected stop writes the last completed stage with stopped=true.
    # Propagate other failures, even if an earlier stage produced a file.
    python3 - "$dest" <<'PYGUARD'
import json
import sys
from pathlib import Path
stages = sorted(Path(sys.argv[1]).glob("stress-*.json"))
if not stages or json.loads(stages[-1].read_text()).get("stopped") is not True:
    sys.exit("benchmark failed without a documented guard stop")
PYGUARD
    protected_stop=true
}
if [[ "${2:-all}" == pool || "${2:-all}" == driver ]]; then
    dest="$out/692"
    python3 "$here/mysql_resources.py" "$out" &
    mkdir -p "$dest"
    python3 "$base/bench.py" scale "$dest" --public-only --seconds 3 --guard "$guard"
    run_stress
    exit 0
fi
if [[ "${2:-all}" == isolated || "${2:-all}" == indexes ]]; then
    dest="$out/50000"
    mkdir -p "$dest"
    for size in 1000 10000 50000; do python3 "$base/scale.py" "$size" "$dest"; done
    python3 "$here/probe.py" "$dest" "$variant" "$2"
    exit 0
fi
for size in 692 1000 10000 50000; do
    dest="$out/$size"
    mkdir -p "$dest"
    if [ "$size" != 692 ]; then
        python3 "$base/scale.py" "$size" "$dest"
    fi
    python3 "$here/probe.py" "$dest" "$variant" parity
    python3 "$base/bench.py" scale "$dest" --guard "$guard" --public-only
    if [ "$size" = 692 ]; then
        python3 "$here/probe.py" "$dest" "$variant" compare
        run_stress
        if [ "$protected_stop" = true ]; then
            sleep 5
            tail -3 "$out/jvm.csv" | awk -F, 'NF!=9 || $9!=0 || $7>=5 || $3/$4>.85 {exit 1}'
            if [ -f "$guard" ]; then mv "$guard" "$dest/guard-stop"; fi
        fi
    fi
done
python3 "$base/size_probe.py" "$dest"
python3 "$base/public_plans.py" "$dest"
if [ "${2:-all}" != matrix ]; then python3 "$here/probe.py" "$dest" "$variant" isolated; fi
