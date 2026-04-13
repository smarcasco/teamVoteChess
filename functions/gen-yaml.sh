#!/bin/bash
export FIREBASE_CONFIG='{"projectId":"voteteamchess"}'
export GCLOUD_PROJECT=voteteamchess
export FUNCTIONS_CONTROL_API=true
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
echo "=== Fetching functions.yaml ==="
curl -s "http://127.0.0.1:$PORT/__/functions.yaml"

kill $SERVER_PID 2>/dev/null
rm -f "$TMPFILE"

