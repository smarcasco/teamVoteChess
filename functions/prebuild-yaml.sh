#!/bin/bash
# Pre-generate functions.yaml for Firebase CLI discovery (avoids HTTP discovery timeout in WSL)
export FIREBASE_CONFIG='{"projectId":"voteteamchess"}'
export GCLOUD_PROJECT=voteteamchess
export FUNCTIONS_CONTROL_API=true
export PORT=8765

TMPOUT=$(mktemp)
./node_modules/.bin/firebase-functions lib/index.js > "$TMPOUT" 2>&1 &
SERVER_PID=$!

# Wait for server to start
for i in $(seq 1 20); do
  sleep 0.5
  if grep -q 'Serving at port' "$TMPOUT" 2>/dev/null; then break; fi
done

echo "=== Fetching spec... ==="
SPEC=$(curl -sf "http://127.0.0.1:$PORT/__/functions.yaml")
CURL_EXIT=$?

kill $SERVER_PID 2>/dev/null
rm -f "$TMPOUT"

if [ $CURL_EXIT -ne 0 ]; then
  echo "ERROR: Could not fetch functions.yaml from discovery server"
  exit 1
fi

# The CLI expects YAML but the SDK returns JSON; parse and convert
echo "$SPEC" > functions.yaml
echo "=== Generated functions.yaml ==="
cat functions.yaml

