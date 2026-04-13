#!/usr/bin/env node
// Wrapper to log env vars and arguments passed by Firebase CLI
const { execFileSync } = require("child_process");
const fs = require("fs");
const path = require("path");

fs.writeFileSync("/tmp/firebase-functions-env.log",
  "ARGS: " + JSON.stringify(process.argv.slice(2)) + "\n" +
  "ENV: " + JSON.stringify({
    FUNCTIONS_CONTROL_API: process.env.FUNCTIONS_CONTROL_API,
    PORT: process.env.PORT,
    GCLOUD_PROJECT: process.env.GCLOUD_PROJECT,
    FIREBASE_CONFIG: process.env.FIREBASE_CONFIG,
  }, null, 2) + "\n"
);

// Forward to real binary
const realBin = path.join(__dirname, "firebase-functions-real");
require(realBin);

