#!/usr/bin/env bash
# Local Nginx HTTPS virtual host with a temporary certificate and disposable DB.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
jar=$(realpath "${1:?current backend bootJar}")
out=$(mktemp -d)
group=outpick-wss-local-$$
cert="$out/certs"
mkdir "$cert"
export RESULT_DIR=${RESULT_DIR:-"$out"}
mkdir -p "$RESULT_DIR"
[[ ! -e "$RESULT_DIR/wss.json" ]]
cleanup() {
    docker rm -fv "$group-web" "$group-api" "$group-db" >/dev/null 2>&1 || true
    docker network rm "$group" >/dev/null 2>&1 || true
    rm -f "$cert/privkey.pem"
}
trap cleanup EXIT
cat > "$out/cert.conf" <<'CONF'
[req]
distinguished_name = dn
x509_extensions = san
prompt = no
[dn]
CN=localhost
[san]
subjectAltName=IP:127.0.0.1,DNS:localhost
basicConstraints=critical,CA:TRUE
CONF
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -config "$out/cert.conf" \
    -keyout "$cert/privkey.pem" -out "$cert/fullchain.pem" >/dev/null 2>&1
docker network create "$group" >/dev/null
export MYSQL_DATABASE=outpick_presence MYSQL_USER=perf
export MYSQL_PASSWORD="$(openssl rand -hex 24)" MYSQL_ROOT_PASSWORD="$(openssl rand -hex 24)"
export AUTH_JWT_SECRET_BASE64="$(openssl rand -base64 48)"
docker run -d --network "$group" --network-alias db --name "$group-db" \
    -e MYSQL_DATABASE -e MYSQL_USER -e MYSQL_PASSWORD -e MYSQL_ROOT_PASSWORD mysql:8.4.13 >/dev/null
for i in {1..90}; do
    if docker exec "$group-db" sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql --protocol=TCP -h127.0.0.1 -uperf outpick_presence -e "SELECT 1"' >/dev/null 2>&1; then break; fi
    sleep 1
done
docker run -d --name "$group-api" --network "$group" --network-alias backend \
    -e MYSQL_DATABASE -e MYSQL_USER -e MYSQL_PASSWORD -e MYSQL_HOST=db -e AUTH_JWT_SECRET_BASE64 \
    --mount "type=bind,source=$jar,target=/check.jar,readonly" --entrypoint java \
    chocobe/outpick-backend:v0 -XX:ActiveProcessorCount=4 -Xmx768m -jar /check.jar \
    --spring.profiles.active=local --server.port=8080 '--app.cors.allowed-origins[0]=https://127.0.0.1:18443' >/dev/null
docker run -d --name "$group-web" --network "$group" -p 127.0.0.1:18443:443 \
    -v "$root/nginx/https.conf:/etc/nginx/conf.d/default.conf:ro" \
    -v "$cert:/etc/letsencrypt/live/outpick.chocobe.shop:ro" chocobe/outpick-frontend:v0 >/dev/null
for i in {1..120}; do
    if curl --cacert "$cert/fullchain.pem" -fsS --max-time 1 https://127.0.0.1:18443/api/v1/auth/csrf >/dev/null 2>&1; then break; fi
    sleep 1
done
NODE_EXTRA_CA_CERTS="$cert/fullchain.pem" node "$here/check.cjs" wss
echo "Local WSS result: $RESULT_DIR/wss.json"
