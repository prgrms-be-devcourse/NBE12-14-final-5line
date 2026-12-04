#!/usr/bin/env bash
# Use only with the specified disposable fixture; writes a new run outside the repository.
set -eu -o pipefail
scripts=$(cd "$(dirname "$0")" && pwd)
repo=$(git -C "$scripts" rev-parse --show-toplevel)
commit=7d7c809ef4d2685ca7becceca173602913eee2e7
out=$(mktemp -d "${TMPDIR:-/tmp}/outpick-baseline.XXXXXXXX")
chmod 700 "$out"
echo "결과 경로 $out"
container=outpick-perf-7d7c809
if docker inspect "$container" >/dev/null 2>&1 || lsof -nP -iTCP:18429 -sTCP:LISTEN >/dev/null; then
    echo "측정용 컨테이너 이름 또는 포트가 이미 사용 중입니다." >&2
    exit 1
fi
mkdir -p "$out/src" "$out/shared"
git -C "$repo" archive "$commit" backend | tar -x -C "$out/src"
gradle -p "$out/src/backend" bootJar >"$out/build.log" 2>&1
export MYSQL_DATABASE=outpick_perf MYSQL_USER=perf MYSQL_PASSWORD MYSQL_ROOT_PASSWORD
MYSQL_PASSWORD=$(openssl rand -hex 24)
MYSQL_ROOT_PASSWORD=$(openssl rand -hex 24)
docker run -d --name "$container" --cpus 2 --memory 1200m -p 127.0.0.1:13429:3306 -e MYSQL_DATABASE -e MYSQL_USER -e MYSQL_PASSWORD -e MYSQL_ROOT_PASSWORD mysql:8.4.13 --innodb-buffer-pool-size=268435456 --performance-schema=ON --performance-schema-consumer-events-statements-history-long=ON >/dev/null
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
    (cd "$out" && exec env -i PATH="$PATH" HOME="$HOME" MYSQL_HOST=127.0.0.1 MYSQL_PORT=13429 MYSQL_DATABASE="$MYSQL_DATABASE" MYSQL_USER="$MYSQL_USER" MYSQL_PASSWORD="$MYSQL_PASSWORD" java -Xms256m -Xmx768m -XX:ActiveProcessorCount=4 -jar "$jar" --spring.profiles.active=local --spring.datasource.hikari.register-mbeans=true --server.address=127.0.0.1 --server.port=18429) >"$out/app.log" 2>&1 &
    app_pid=$!
    for i in {1..180}; do
        kill -0 "$app_pid" || return 1
        if grep -q 'Started .*Application' "$out/app.log"; then return; fi
        sleep 1
    done
    return 1
}
start_app
java "$scripts/Monitor.java" "$app_pid" "$out" >"$out/jvm.csv" &
monitor_pid=$!
for i in {1..30}; do grep -q '^epoch_ms' "$out/jvm.csv" && break; sleep 1; done
grep -q '^epoch_ms' "$out/jvm.csv"
guard="$out/pressure.stop"
cd "$scripts"
for mode in smoke baseline load; do python3 bench.py "$mode" "$out/shared" --guard "$guard"; done
python3 dbprobe.py "$out/shared"
python3 plans.py "$out/src" "$out/shared"
python3 bench.py spike "$out/shared" --guard "$guard" --public-only
python3 bench.py soak "$out/shared" --guard "$guard" --public-only --seconds 120
python3 bench.py stress "$out/shared" --guard "$guard" --public-only || {
    if [ ! -f "$guard" ]; then exit 1; fi
    # Continue only with a separate, serial experiment after the pool has drained.
    sleep 5
    tail -3 "$out/jvm.csv" | awk -F, 'NF!=9 || $9!=0 || $7>=5 || $3/$4>.85 {exit 1}'
    mv "$guard" "$out/stress-trigger-record"
}
python3 journeys.py "$out/profiles" "$guard"
for scale in 1000 10000 50000; do
    python3 scale.py "$scale" "$out/$scale"
    python3 plans.py "$out/src" "$out/$scale"
    python3 bench.py scale "$out/$scale" --guard "$guard" --public-only
done
python3 size_probe.py "$out/50000"
python3 public_plans.py "$out/50000"
python3 ops.py "$out/operations"
touch "$out/monitor.stop"
wait "$monitor_pid"; monitor_pid=
kill "$app_pid"; wait "$app_pid" || true; app_pid=
start_app
python3 cold.py "$out/cold"
kill "$app_pid"; wait "$app_pid" || true; app_pid=
docker exec "$container" sh -ec 'test ! -e /etc/mysql/conf.d/outpick-perf-cold.cnf; printf "[mysqld]\ninnodb_buffer_pool_load_at_startup=OFF\ninnodb_buffer_pool_dump_at_shutdown=OFF\n" > /etc/mysql/conf.d/outpick-perf-cold.cnf'
docker restart "$container" >/dev/null
for i in {1..60}; do
    if docker exec "$container" sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -uperf -Ne "SELECT 1"' >/dev/null 2>&1; then break; fi
    sleep 1
done
python3 buffer.py "$out/cold"
