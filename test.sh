#!/usr/bin/env bash
set -u

ROOT_DIR=$(cd "$(dirname "$0")" && pwd)
STARTER_DIR="$ROOT_DIR/Assignment reference Javascript files"
TMP_DIR=$(mktemp -d)

PORT=4001 node "$STARTER_DIR/backend.js" >"$TMP_DIR/backend-4001.log" 2>&1 &
BACKEND1_PID=$!
PORT=4002 node "$STARTER_DIR/backend.js" >"$TMP_DIR/backend-4002.log" 2>&1 &
BACKEND2_PID=$!
node "$STARTER_DIR/proxy.js" >"$TMP_DIR/proxy.log" 2>&1 &
PROXY_PID=$!

cleanup() {
  kill "$PROXY_PID" "$BACKEND1_PID" "$BACKEND2_PID" 2>/dev/null || true
  wait "$PROXY_PID" "$BACKEND1_PID" "$BACKEND2_PID" 2>/dev/null || true
  rm -rf "$TMP_DIR"
}
trap cleanup EXIT

for _ in $(seq 1 50); do
  if curl -s --fail http://localhost:4001/health >/dev/null 2>&1 && \
     curl -s --fail http://localhost:4002/health >/dev/null 2>&1; then
    break
  fi
  sleep 0.1
done

printf 'Request distribution:\n'
for i in $(seq 1 4); do
  RESPONSE=$(curl -s http://localhost:3000/) 
  printf '%d %s\n' "$i" "$RESPONSE"
done

sleep 5.1

printf '\nHTTP status codes (burst, then rate limited):\n'
for i in $(seq 1 8); do
  STATUS=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:3000/)
  printf '%d %s\n' "$i" "$STATUS"
done

printf '\nRefill after 1.1 seconds:\n'
sleep 1.1
curl -i -s http://localhost:3000/
