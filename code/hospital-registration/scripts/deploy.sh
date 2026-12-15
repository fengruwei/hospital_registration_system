#!/bin/sh
set -eu

cd "$(dirname "$0")/.."

if [ ! -f .env ]; then
  echo "缺少 .env，请复制 .env.example 并填写 DB_PASSWORD、JWT_SECRET" >&2
  exit 1
fi

docker compose config -q
docker compose up -d --build --remove-orphans

attempt=0
until curl -fsS http://127.0.0.1/health >/dev/null 2>&1; do
  attempt=$((attempt + 1))
  if [ "$attempt" -ge 30 ]; then
    echo "Nginx 健康检查超时" >&2
    docker compose ps
    exit 1
  fi
  sleep 2
done

echo "部署完成，HTTP 入口: http://127.0.0.1"
docker compose ps
