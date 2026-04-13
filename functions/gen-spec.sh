#!/bin/bash
set -e
export FIREBASE_CONFIG='{"projectId":"voteteamchess"}'
export GCLOUD_PROJECT=voteteamchess

# Start the firebase-functions discovery server in background
./node_modules/.bin/firebase-functions lib/index.js &
SERVER_PID=$!

# Wait for it to print the port
sleep 4

# Find the port it bound to
PORT=$(ss -tlnp 2>/dev/null | grep "pid=$SERVER_PID" | grep -oP ':\K[0-9]+' | head -1)
if [ -z "$PORT" ]; then
  # fallback: try common range
  PORT=$(ss -tlnp 2>/dev/null | grep node | grep -oP ':\K[0-9]+' | head -1)
fi

echo "Server PID=$SERVER_PID PORT=$PORT"

if [ -n "$PORT" ]; then
  curl -s "http://127.0.0.1:$PORT/__/functions.yaml" > functions.yaml
  echo "--- functions.yaml ---"
  cat functions.yaml
fi

kill $SERVER_PID 2>/dev/null || true

