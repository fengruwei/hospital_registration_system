#!/bin/sh
set -eu

base_url="${BASE_URL:-http://127.0.0.1}"
tmp_dir=$(mktemp -d)
trap 'rm -rf "$tmp_dir"' EXIT

if command -v python3 >/dev/null 2>&1; then
  python_bin=python3
else
  python_bin=python
fi

health=$(curl -fsS "$base_url/health")
[ "$health" = "ok" ] || { echo "health 返回值异常: $health" >&2; exit 1; }

curl -fsS "$base_url/" >/dev/null
curl -fsS "$base_url/forgot-password" >/dev/null

login=$(curl -fsS -H 'Content-Type: application/json' \
  -d '{"username":"patient_zhang","password":"123456"}' \
  "$base_url/api/auth/login")
token=$(printf '%s' "$login" | "$python_bin" -c \
  'import json,sys; data=json.load(sys.stdin); assert data["code"]==0; print(data["data"]["token"])')

curl -fsS -H "Authorization: Bearer $token" "$base_url/api/auth/me" >/dev/null

nonce="smoke-$(date +%s)-$$-nonce-0000"
missing_idempotency_body=$(curl -sS \
  -H "Authorization: Bearer $token" \
  -H 'Content-Type: application/json' \
  -H "X-Request-Nonce: $nonce" \
  -d '{"scheduleId":999999}' "$base_url/api/registration/create")
missing_idempotency_code=$(printf '%s' "$missing_idempotency_body" | "$python_bin" -c \
  'import json,sys; print(json.load(sys.stdin).get("code"))')
[ "$missing_idempotency_code" = "400" ] || {
  echo "缺少 Idempotency-Key 应返回业务码 400，实际 $missing_idempotency_code" >&2
  exit 1
}

nonce="smoke-$(date +%s)-$$-replay-0000"
first_status=$(curl -sS -o /dev/null -w '%{http_code}' \
  -H "Authorization: Bearer $token" \
  -H 'Content-Type: application/json' \
  -H "X-Request-Nonce: $nonce" \
  -H "Idempotency-Key: smoke-$nonce" \
  -d '{"scheduleId":999999}' "$base_url/api/registration/create")
replay_status=$(curl -sS -o /dev/null -w '%{http_code}' \
  -H "Authorization: Bearer $token" \
  -H 'Content-Type: application/json' \
  -H "X-Request-Nonce: $nonce" \
  -H "Idempotency-Key: smoke-$nonce" \
  -d '{"scheduleId":999999}' "$base_url/api/registration/create")
[ "$first_status" = "200" ] || {
  echo "首次写请求应进入业务处理，实际 HTTP $first_status" >&2
  exit 1
}
[ "$replay_status" = "409" ] || {
  echo "重复 nonce 应返回 409，实际 HTTP $replay_status" >&2
  exit 1
}

echo "冒烟测试通过: health/SPA/登录/个人接口/幂等头/防重放"
