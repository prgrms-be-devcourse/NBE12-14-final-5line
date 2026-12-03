#!/usr/bin/env bash
# Isolated Nginx regression with a synthetic public/withdrawn place; no real backend.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
tmp=$(mktemp -d)
group=outpick-proxy-test-$$
image=${NGINX_TEST_IMAGE:-chocobe/outpick-frontend:v0}
cleanup() {
  docker rm -f "$group-web" "$group-api" >/dev/null 2>&1 || true
  docker network rm "$group" >/dev/null 2>&1 || true
  rm -rf "$tmp"
}
trap cleanup EXIT
mkdir -p "$tmp/certs" "$tmp/html/places/p/1" "$tmp/acme/.well-known/acme-challenge"
printf 'fixture-place' > "$tmp/html/places/p/1/index.html"
printf 'fixture-place' > "$tmp/html/places/p/1/index.txt"
printf 'not found' > "$tmp/html/404.html"
printf 'acme' > "$tmp/acme/.well-known/acme-challenge/test"
chmod -R a+rX "$tmp/html" "$tmp/acme"
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=localhost \
  -keyout "$tmp/certs/privkey.pem" -out "$tmp/certs/fullchain.pem" >/dev/null 2>&1
mkdir -p "$tmp/1" "$tmp/2"
printf 'public' > "$tmp/1/publication"
printf 'public' > "$tmp/2/publication"
printf 'live-index' > "$tmp/sitemap.xml"
cat > "$tmp/backend.conf" <<'NGINX'
server {
  listen 8080;
  location /api/v1/places/ { alias /fixture/; }
}
NGINX
docker network create "$group" >/dev/null
chmod a+rx "$tmp"
docker run -d --network "$group" --network-alias backend --name "$group-api" \
  -v "$tmp/backend.conf:/etc/nginx/conf.d/default.conf:ro" -v "$tmp:/fixture:ro" "$image" >/dev/null
docker run -d --network "$group" --name "$group-web" -p 127.0.0.1::443 -p 127.0.0.1::80 \
  -v "$root/nginx/https.conf:/etc/nginx/conf.d/default.conf:ro" \
  -v "$tmp/certs:/etc/letsencrypt/live/outpick.chocobe.shop:ro" -v "$tmp/html:/usr/share/nginx/html:ro" \
  -v "$tmp/acme:/var/www/certbot:ro" "$image" >/dev/null
http=http://$(docker port "$group-web" 80/tcp)
https=https://$(docker port "$group-web" 443/tcp)
curl -fsS --retry 10 --retry-connrefused "$http/.well-known/acme-challenge/test" | grep -qx acme
[[ $(curl -s -o /dev/null -w '%{http_code}' "$http/") == 308 ]]
for path in /places/p/1/ /places/p/1/index.html /places/p/1/index.txt; do
  curl -kfsS -D "$tmp/headers" "$https$path" | grep -qx fixture-place
done
for name in Strict-Transport-Security Content-Security-Policy X-Content-Type-Options X-Frame-Options Permissions-Policy Referrer-Policy; do
  grep -iq "^$name:" "$tmp/headers"
done
curl -kfsS "$https/sitemap.xml" | grep -qx live-index
[[ $(curl -ksS -o /dev/null -w '%{http_code}' "$https/places/p/2/") == 302 ]]
mv "$tmp/1" "$tmp/withdrawn"
for path in /places/p/1/ /places/p/1/index.html /places/p/1/index.txt; do
  [[ $(curl -ksS -o "$tmp/response" -w '%{http_code}' "$https$path") == 404 ]]
  ! grep -q fixture-place "$tmp/response" || exit 1
done
echo 'PASS HTTP redirect, ACME, TLS headers and publication withdrawal for HTML and Next data'
