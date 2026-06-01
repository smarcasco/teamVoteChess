/**
 * Sube una historia (story) desde un JSON local a Firestore.
 *
 * Uso:
 *   node scripts/upload_story_to_firestore.js [path/to/story.json] [storyId]
 *
 *   - path/to/story.json  (opcional) Por defecto: app/src/main/assets/stories/sample_story.json
 *   - storyId             (opcional) Sobreescribe el campo "id" del JSON.
 *
 * Requiere gcloud CLI autenticado (igual que upload-chess960.js):
 *   gcloud auth print-access-token
 *
 * Estructura del JSON:
 * {
 *   "id": "sample_story_01",
 *   "name": { "es": "...", "en": "..." },
 *   "description": { "es": "...", "en": "..." },
 *   "category": "...",
 *   "subcategory": "...",
 *   "moves": {
 *     "1": {
 *       "correctMove": "e4",
 *       "description": { "es": "...", "en": "..." },
 *       "moves": {
 *         "e4":      { "es": "...", "en": "..." },
 *         "d4":      { "es": "...", "en": "..." },
 *         "default": { "es": "...", "en": "..." }
 *       }
 *     }
 *   }
 * }
 */

'use strict';

const https    = require('https');
const fs       = require('fs');
const path     = require('path');
const { execSync } = require('child_process');

const PROJECT_ID = 'voteteamchess';
const BASE_PATH  = `/v1/projects/${PROJECT_ID}/databases/(default)/documents`;

// ---------------------------------------------------------------------------
// Auth
// ---------------------------------------------------------------------------
function getAccessToken() {
    return execSync('gcloud auth print-access-token', { encoding: 'utf8' }).trim();
}

// ---------------------------------------------------------------------------
// Firestore REST helpers
// ---------------------------------------------------------------------------
function sv(s)  { return { stringValue: String(s) }; }
function mv(obj) {
    // Converts a plain JS object { key: {stringValue:...} | mapValue:... } into a mapValue
    return { mapValue: { fields: obj } };
}
function localizedMap(locObj) {
    // locObj is e.g. { "es": "texto", "en": "text" }
    const fields = {};
    for (const [lang, text] of Object.entries(locObj || {})) {
        fields[lang] = sv(text);
    }
    return mv(fields);
}

function httpsRequest(method, urlPath, body, token) {
    return new Promise((resolve, reject) => {
        const data = body ? JSON.stringify(body) : null;
        const opts = {
            hostname: 'firestore.googleapis.com',
            path: urlPath,
            method,
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`,
                ...(data ? { 'Content-Length': Buffer.byteLength(data) } : {}),
            },
        };
        const req = https.request(opts, res => {
            let raw = '';
            res.on('data', c => (raw += c));
            res.on('end', () => {
                if (res.statusCode >= 200 && res.statusCode < 300) {
                    resolve(raw ? JSON.parse(raw) : {});
                } else {
                    reject(new Error(`HTTP ${res.statusCode}: ${raw}`));
                }
            });
        });
        req.on('error', reject);
        if (data) req.write(data);
        req.end();
    });
}

const httpsPost  = (p, body, token) => httpsRequest('POST',  p, body, token);
const httpsPatch = (p, body, token) => httpsRequest('PATCH', p, body, token);

// ---------------------------------------------------------------------------
// Build Firestore field maps
// ---------------------------------------------------------------------------
function buildStoryFields(raw) {
    return {
        name:        localizedMap(raw.name        || {}),
        description: localizedMap(raw.description || {}),
        category:    sv(raw.category    || ''),
        subcategory: sv(raw.subcategory || ''),
    };
}

function buildMoveFields(mv_obj) {
    const fields = {};
    if (mv_obj.correctMove) {
        fields.correctMove = sv(mv_obj.correctMove);
    }
    if (mv_obj.description) {
        fields.description = localizedMap(mv_obj.description);
    }
    // Per-SAN entries and "default"
    const inner = mv_obj.moves || {};
    for (const [san, desc] of Object.entries(inner)) {
        if (desc && typeof desc === 'object') {
            fields[san] = localizedMap(desc);
        } else if (typeof desc === 'string') {
            fields[san] = localizedMap({ es: desc });
        }
    }
    return fields;
}

// ---------------------------------------------------------------------------
// Main
// ---------------------------------------------------------------------------
async function uploadStory() {
    const argv = process.argv.slice(2);
    const defaultJson = path.resolve(__dirname, '../app/src/main/assets/stories/sample_story.json');
    const storyJsonPath   = argv[0] ? path.resolve(argv[0]) : defaultJson;
    const overrideStoryId = argv[1] || null;

    if (!fs.existsSync(storyJsonPath)) {
        console.error('Story JSON no encontrado:', storyJsonPath);
        process.exit(2);
    }

    let raw;
    try {
        raw = JSON.parse(fs.readFileSync(storyJsonPath, 'utf8'));
    } catch (e) {
        console.error('Error al parsear JSON:', e.message);
        process.exit(2);
    }

    const storyId = overrideStoryId || raw.id || null;
    if (!storyId) {
        console.error('No se encontró un id en el JSON. Pasa el storyId como segundo argumento.');
        process.exit(2);
    }

    console.log('Obteniendo token de gcloud...');
    const token = getAccessToken();
    console.log('Token obtenido ✔\n');

    // 1. Escribir documento de la story
    const storyDocPath = `${BASE_PATH}/stories/${encodeURIComponent(storyId)}`;
    const storyBody = { fields: buildStoryFields(raw) };

    console.log(`Escribiendo story "${storyId}"...`);
    await httpsPatch(storyDocPath, storyBody, token);
    console.log(`✔ Story "${storyId}" escrita.\n`);

    // 2. Escribir moves en la subcolección
    const moves    = raw.moves || {};
    const moveKeys = Object.keys(moves).sort((a, b) => {
        const ai = parseInt(a), bi = parseInt(b);
        return (!isNaN(ai) && !isNaN(bi)) ? ai - bi : a.localeCompare(b);
    });

    if (moveKeys.length === 0) {
        console.log('No hay movimientos en el JSON, se salta la subcolección moves.');
    }

    // Use batchWrite for moves
    const writes = moveKeys.map(mk => {
        const fields = buildMoveFields(moves[mk]);
        return {
            update: {
                name:   `projects/${PROJECT_ID}/databases/(default)/documents/stories/${encodeURIComponent(storyId)}/moves/${encodeURIComponent(mk)}`,
                fields,
            },
        };
    });

    if (writes.length > 0) {
        console.log(`Escribiendo ${writes.length} move(s) en batchWrite...`);
        await httpsPost(`${BASE_PATH}:batchWrite`, { writes }, token);
        moveKeys.forEach(mk => console.log(`  ✔ move ${mk}`));
    }

    console.log('\n✔ Completado. Historia subida a Firestore en la colección "stories".');
}

uploadStory().catch(err => {
    console.error('Error durante la subida:', err.message || err);
    process.exit(1);
});
