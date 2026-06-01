/*
Simple Node.js script to upload a story JSON to Firestore.

Usage:
  1) Install dependencies (once):
     npm install firebase-admin

  2) Provide a Firebase service account JSON file and set env var FIREBASE_SERVICE_ACCOUNT
     or put it at `scripts/serviceAccountKey.json`.

  3) Run:
     node scripts/upload_story_to_firestore.js path/to/story.json [storyId]

If story JSON contains an `id` field or you pass storyId as second arg, that id will be used
for the story document. Otherwise an auto-id will be generated.

The expected story JSON structure (example included in repo at app/src/main/assets/stories/sample_story.json):
{
  "id": "optional-id",
  "name": {"es":"...","en":"..."},
  "description": {"es":"...","en":"..."},
  "category": "...",
  "subcategory": "...",
  "moves": {
    "1": {
      "correctMove": "e4",
      "description": {"es":"...","en":"..."},
      "moves": {
        "e4": {"es":"...","en":"..."},
        "d4": {"es":"...","en":"..."},
        "default": {"es":"...","en":"..."}
      }
    }
  }
}
*/

const fs = require('fs');
const path = require('path');

async function main() {
  const argv = process.argv.slice(2);
  if (argv.length < 1) {
    console.error('Usage: node upload_story_to_firestore.js path/to/story.json [storyId]');
    process.exit(2);
  }

  const storyPath = path.resolve(argv[0]);
  const overrideStoryId = argv[1];
  const serviceAccountPath = process.env.FIREBASE_SERVICE_ACCOUNT || path.resolve(__dirname, 'serviceAccountKey.json');

  if (!fs.existsSync(storyPath)) {
    console.error('Story JSON not found:', storyPath);
    process.exit(2);
  }

  if (!fs.existsSync(serviceAccountPath)) {
    console.error('Firebase service account file not found. Set FIREBASE_SERVICE_ACCOUNT env or place file at', serviceAccountPath);
    process.exit(2);
  }

  const admin = require('firebase-admin');
  const serviceAccount = require(serviceAccountPath);

  try {
    admin.initializeApp({
      credential: admin.credential.cert(serviceAccount),
    });
  } catch (e) {
    // initializeApp may be called multiple times in dev; ignore if already initialized
    if (!/already exists/u.test(String(e))) {
      console.error('Failed to initialize firebase-admin:', e);
      process.exit(1);
    }
  }

  const firestore = admin.firestore();

  let raw;
  try {
    raw = JSON.parse(fs.readFileSync(storyPath, 'utf8'));
  } catch (e) {
    console.error('Failed to parse JSON:', e.message);
    process.exit(2);
  }

  const storyId = overrideStoryId || raw.id || null;

  // Build story document fields
  const storyDoc = {
    name: raw.name || {},
    description: raw.description || {},
    category: raw.category || '',
    subcategory: raw.subcategory || ''
  };

  try {
    let storyRef;
    if (storyId) {
      storyRef = firestore.collection('stories').doc(String(storyId));
      await storyRef.set(storyDoc);
      console.log('Wrote story document with id:', String(storyId));
    } else {
      storyRef = await firestore.collection('stories').add(storyDoc);
      console.log('Created story document with auto-id:', storyRef.id);
    }

    // Write moves into subcollection 'moves' with doc ids as move indices
    const moves = raw.moves || {};
    const moveKeys = Object.keys(moves).sort((a,b) => {
      const ai = parseInt(a); const bi = parseInt(b);
      if (!isNaN(ai) && !isNaN(bi)) return ai - bi;
      return a.localeCompare(b);
    });

    for (const mk of moveKeys) {
      const mv = moves[mk];
      if (!mv) continue;
      const moveDocData = {};
      if (mv.correctMove) moveDocData.correctMove = mv.correctMove;
      if (mv.description) moveDocData.description = mv.description;

      // Flatten the per-SAN moves and default into fields in the move document
      if (mv.moves && typeof mv.moves === 'object') {
        for (const [san, desc] of Object.entries(mv.moves)) {
          // Keep map values as-is. If value is a string, convert to {es: <string>} as convenience
          if (desc && typeof desc === 'object') {
            moveDocData[san] = desc;
          } else if (typeof desc === 'string') {
            moveDocData[san] = { es: desc };
          }
        }
      }

      const docId = String(mk);
      await storyRef.collection('moves').doc(docId).set(moveDocData);
      console.log('Wrote move', docId);
    }

    console.log('Done. Story uploaded to Firestore under collection "stories".');
  } catch (e) {
    console.error('Error writing to Firestore:', e);
    process.exit(1);
  }
}

main();

