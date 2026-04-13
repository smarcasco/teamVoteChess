#!/bin/bash
export FIREBASE_CONFIG='{"projectId":"voteteamchess"}'
export GCLOUD_PROJECT=voteteamchess
export PORT=8765

TMPFILE=$(mktemp)
./node_modules/.bin/firebase-functions lib/index.js > "$TMPFILE" 2>&1 &
SERVER_PID=$!

for i in $(seq 1 20); do
  sleep 0.5
  PORT_FOUND=$(grep -oP 'Serving at port \K[0-9]+' "$TMPFILE" 2>/dev/null | head -1)
  if [ -n "$PORT_FOUND" ]; then break; fi
done

echo "=== Server output ==="
cat "$TMPFILE"
echo "=== Testing endpoints ==="

for EP in "/__/functions.yaml" "/__/functions.json" "/functions.yaml" "/" "/__/"; do
  echo "--- $EP ---"
  curl -s -o /dev/null -w "%{http_code}" "http://127.0.0.1:$PORT$EP"
  echo ""
done

# Get all routes from the 404 page title hints
echo "--- Full response from / ---"
curl -s "http://127.0.0.1:$PORT/"

kill $SERVER_PID 2>/dev/null
rm -f "$TMPFILE"

