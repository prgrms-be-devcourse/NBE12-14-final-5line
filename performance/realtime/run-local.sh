#!/usr/bin/env bash
# Requires optimized pre-feature JAR, current JAR, Docker MySQL 8.4.13, Java 25 and frontend npm ci.
set -euo pipefail
before=$(realpath "${1:?optimized pre-feature bootJar}")
after=$(realpath "${2:?current bootJar}")
here=$(cd "$(dirname "$0")" && pwd)
out=$(mktemp -d)
chmod 700 "$out"
container=outpick-presence-check-$$
export MYSQL_DATABASE=outpick_presence MYSQL_USER=perf
export PRESENCE_SIGNING_SECRET="$(openssl rand -base64 48)"
export MYSQL_PASSWORD="$(openssl rand -hex 24)" MYSQL_ROOT_PASSWORD="$(openssl rand -hex 24)"
pids=()
cleanup() {
    touch "$out/monitor.stop"
    for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null || true; done
    docker rm -fv "$container" >/dev/null 2>&1 || true
}
for port in 13439 18439 18440; do
    if lsof -nP -iTCP:"$port" -sTCP:LISTEN >/dev/null; then echo "Local port $port is in use"; exit 2; fi
done
export RESULT_DIR=${RESULT_DIR:-"$out/results"}
mkdir -p "$RESULT_DIR"
if [[ -n "$(ls -A "$RESULT_DIR")" ]]; then
    echo "Choose an empty RESULT_DIR to preserve earlier measurements"
    exit 2
fi
echo "Measurement output: $RESULT_DIR"
docker run -d --name "$container" --cpus 2 --memory 1200m -p 127.0.0.1:13439:3306 \
    -e MYSQL_DATABASE -e MYSQL_USER -e MYSQL_PASSWORD -e MYSQL_ROOT_PASSWORD mysql:8.4.13 \
    --innodb-buffer-pool-size=268435456 --performance-schema=ON >/dev/null
trap cleanup EXIT
for i in {1..90}; do
    if docker exec "$container" sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -h127.0.0.1 -uperf outpick_presence -e "SELECT 1"' >/dev/null 2>&1; then break; fi
    sleep 1
done
start() {
    jar=$1; port=$2; shift 2
    env -i PATH="$PATH" HOME="$HOME" MYSQL_HOST=127.0.0.1 MYSQL_PORT=13439 MYSQL_DATABASE="$MYSQL_DATABASE" \
        MYSQL_USER="$MYSQL_USER" MYSQL_PASSWORD="$MYSQL_PASSWORD" AUTH_JWT_SECRET_BASE64="$PRESENCE_SIGNING_SECRET" java -Xms256m -Xmx768m -XX:ActiveProcessorCount=4 \
        -jar "$jar" --spring.profiles.active=local --server.address=127.0.0.1 --server.port="$port" \
        --spring.datasource.hikari.register-mbeans=true "$@" >"$out/$port.log" 2>&1 &
    local child=$!; pids+=("$child")
    for i in {1..160}; do
        kill -0 "$child" || return 1
        grep -q 'Started .*Application' "$out/$port.log" && return
        sleep 1
    done
    return 1
}
start "$after" 18439 --outpick.presence.tickets-per-ip=1500 '--app.cors.allowed-origins[0]=http://localhost:3000' '--app.cors.allowed-origins[1]=http://localhost:31439'
start "$before" 18440 --spring.flyway.enabled=false
java "$here/../backend-baseline/Monitor.java" "${pids[0]}" "$out" >"$RESULT_DIR/resources.csv" &
pids+=("$!")
export PRESSURE_FILE="$out/pressure.stop"
node "$here/check.cjs"
node "$here/check.cjs" http
PRESENCE_TEST_CONTAINER="$container" PRESENCE_TEST_PID="${pids[0]}" node "$here/check.cjs" hold

PRESENCE_TEST_CONTAINER="$container" node "$here/roles.cjs"
PRESENCE_TEST_CONTAINER="$container" node "$here/check.cjs" visibility

# Optional: prebuild frontend for http://localhost:18439 and provide a Chromium executable.
if [[ "${CAPTURE_BROWSER:-0}" == 1 ]]; then
    [[ -f "$here/../../frontend/out/index.html" ]]
    if lsof -nP -iTCP:31439 -sTCP:LISTEN >/dev/null; then echo "Test web port is in use"; exit 2; fi
    python3 -m http.server 31439 --bind 127.0.0.1 --directory "$here/../../frontend/out" >"$out/web.log" 2>&1 &
    pids+=("$!")
    node "$here/capture.cjs"
fi
