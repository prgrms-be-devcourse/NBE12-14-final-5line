#!/usr/bin/env bash
# Check Compose interpolation without reading a deployment .env or starting containers.
set -euo pipefail
cd "$(dirname "$0")/../.."
python3 - <<'CHECK'
import json
import os
import subprocess

env = {key: os.environ[key] for key in ("PATH", "HOME") if key in os.environ}
mail = ("MAIL_HOST", "MAIL_USERNAME", "MAIL_PASSWORD", "PASSWORD_RESET_FROM")
for key in (*mail, "MYSQL_DATABASE", "MYSQL_USER", "MYSQL_PASSWORD",
            "MYSQL_ROOT_PASSWORD", "AUTH_JWT_SECRET_BASE64"):
    env[key] = "config-test-only"
for overlay in ([], ["-f", "compose.https.yaml"]):
    command = ["docker", "compose", "--env-file", "/dev/null", "-f", "compose.deploy.yaml",
               *overlay, "config", "--format", "json"]
    rendered = subprocess.run(command, env=env, check=True, capture_output=True)
    backend = json.loads(rendered.stdout)["services"]["backend"]["environment"]
    assert backend["SPRING_PROFILES_ACTIVE"] == "prod"
    assert backend["AUTH_COOKIE_SECURE"] == "true"
    assert all(backend[name] == env[name] for name in mail)
    for name in mail:
        missing = {key: value for key, value in env.items() if key != name}
        assert subprocess.run(command, env=missing, capture_output=True).returncode != 0
print("PASS both production Compose variants and missing SMTP settings")
CHECK
