#!/usr/bin/env bash
# scripts/deploy-full-wsl.sh
# Deploy Firebase project from WSL (functions, Firestore rules/indexes, hosting).
# Usage:
#   ./scripts/deploy-full-wsl.sh [PROJECT_ID]
# If PROJECT_ID is omitted the script tries to read .firebaserc default or falls back to 'voteteamchess'.

set -euo pipefail
IFS=$'\n\t'

REPO_ROOT="/mnt/c/workspaces/projects/VoteChess"
cd "$REPO_ROOT"

# Determine project id
PROJECT_ID="${1:-}"
if [ -z "$PROJECT_ID" ]; then
  if [ -f .firebaserc ]; then
    # try to extract default project using grep
    PROJECT_ID=$(grep -Po '(?<="default"\s*:\s*")[^"]+' .firebaserc || true)
  fi
  PROJECT_ID=${PROJECT_ID:-voteteamchess}
fi

echo "[deploy] Repo root: $REPO_ROOT"
echo "[deploy] Using Firebase project: $PROJECT_ID"

# Ensure nvm + node
if ! command -v node >/dev/null 2>&1; then
  echo "[deploy] node not found. Installing nvm and Node 22..."
  # Install nvm
  curl -fsSL https://raw.githubusercontent.com/nvm-sh/nvm/v0.39.5/install.sh | bash
  export NVM_DIR="$HOME/.nvm"
  # shellcheck source=/dev/null
  [ -s "$NVM_DIR/nvm.sh" ] && . "$NVM_DIR/nvm.sh"
  nvm install 22
  nvm use 22
else
  echo "[deploy] node found: $(node -v)"
fi

# Ensure firebase-tools installed globally in WSL
if ! command -v firebase >/dev/null 2>&1; then
  echo "[deploy] firebase CLI not found. Installing firebase-tools globally..."
  npm install -g firebase-tools
fi

echo "[deploy] firebase CLI: $(firebase --version)"

# Build functions
echo "[deploy] Installing and building functions..."
cd "$REPO_ROOT/functions"
# Prefer clean install
npm ci
# run lint/build as in firebase.json predeploy
npm --prefix "$REPO_ROOT/functions" run lint || true
npm --prefix "$REPO_ROOT/functions" run build

# Go back to repo root
cd "$REPO_ROOT"

# Login step - interactive if FIREBASE_TOKEN not provided
if [ -z "${FIREBASE_TOKEN:-}" ]; then
  echo "[deploy] No FIREBASE_TOKEN env var detected. Please login interactively if you haven't already."
  echo "If you run this on a CI, generate a token with: firebase login:ci and set FIREBASE_TOKEN environment variable."
  echo "Launching: firebase login"
  firebase login || {
    echo "[deploy] firebase login failed or was cancelled. You can run: firebase login --no-localhost if you have no GUI."
    exit 1
  }
else
  echo "[deploy] Using FIREBASE_TOKEN for non-interactive deploy."
fi

# Deploy sequence: Firestore rules/indexes, Functions, Hosting (if present)
# Deploy Firestore rules and indexes
if [ -f firestore.rules ] || [ -f firestore.indexes.json ]; then
  echo "[deploy] Deploying Firestore rules and indexes..."
  if [ -f firestore.rules ]; then
    firebase deploy --only firestore:rules --project "$PROJECT_ID" ${FIREBASE_TOKEN:+--token "$FIREBASE_TOKEN"}
  fi
  if [ -f firestore.indexes.json ]; then
    firebase deploy --only firestore:indexes --project "$PROJECT_ID" ${FIREBASE_TOKEN:+--token "$FIREBASE_TOKEN"}
  fi
fi

# Deploy functions
echo "[deploy] Deploying Cloud Functions..."
# The firebase CLI will run functions predeploy hooks declared in firebase.json
firebase deploy --only functions --project "$PROJECT_ID" ${FIREBASE_TOKEN:+--token "$FIREBASE_TOKEN"}

# Deploy hosting if configured
if [ -f firebase.json ] && grep -q '"hosting"' firebase.json; then
  echo "[deploy] Deploying Hosting..."
  firebase deploy --only hosting --project "$PROJECT_ID" ${FIREBASE_TOKEN:+--token "$FIREBASE_TOKEN"}
fi

# Print deployed functions and tail logs hint
echo "[deploy] Listing functions..."
firebase functions:list --project "$PROJECT_ID"

echo "[deploy] To stream logs run: firebase functions:log --project $PROJECT_ID"

echo "[deploy] Done."

