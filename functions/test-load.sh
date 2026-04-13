#!/bin/bash
export FIREBASE_CONFIG='{"projectId":"voteteamchess"}'
node -e "require('./lib/index.js'); console.log('loaded ok');" 2>&1

