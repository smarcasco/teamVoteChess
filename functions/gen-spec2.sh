#!/bin/bash
export FIREBASE_CONFIG='{"projectId":"voteteamchess"}'
export GCLOUD_PROJECT=voteteamchess

# Start the server and capture output
TMPFILE=$(mktemp)
./node_modules/.bin/firebase-functions lib/index.js > "$TMPFILE" 2>&1 &
SERVER_PID=$!

# Wait for "Serving at port" line
for i in $(seq 1 20); do
  sleep 0.5
  PORT=$(grep -oP 'Serving at port \K[0-9]+' "$TMPFILE" 2>/dev/null | head -1)
  if [ -n "$PORT" ]; then
    break
  fi
done

echo "PID=$SERVER_PID PORT=$PORT"
cat "$TMPFILE"

if [ -n "$PORT" ]; then
  echo "--- Curling 127.0.0.1:$PORT ---"
  curl -v "http://127.0.0.1:$PORT/__/functions.yaml" 2>&1
fi

kill $SERVER_PID 2>/dev/null || true
rm -f "$TMPFILE"

